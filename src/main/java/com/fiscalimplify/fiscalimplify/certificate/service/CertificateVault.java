package com.fiscalimplify.fiscalimplify.certificate.service;

import com.fiscalimplify.fiscalimplify.certificate.dto.CertificateDto;
import com.fiscalimplify.fiscalimplify.certificate.entity.CompanyCertificate;
import com.fiscalimplify.fiscalimplify.certificate.repository.CompanyCertificateRepository;
import com.fiscalimplify.fiscalimplify.certificate.vo.A1Credential;
import com.fiscalimplify.fiscalimplify.certificate.vo.WrappedKey;
import com.fiscalimplify.fiscalimplify.commons.crypto.Digests;
import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import com.fiscalimplify.fiscalimplify.commons.exception.ResourceNotFoundException;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.commons.vo.Cnpj;
import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import com.fiscalimplify.fiscalimplify.company.repository.IssuerRepository;
import com.fiscalimplify.fiscalimplify.storage.service.DocumentStorage;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Cofre dos certificados A1. Confere titular, validade e cadeia antes de guardar, e só abre o certificado em
 * memória na hora de usar.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CertificateVault {

	private static final int MAXIMUM_FILE_BYTES = 50 * 1024;

	private static final String INVALID = "invalid_certificate";

	private final A1CertificateReader reader;

	private final EnvelopeCipher cipher;

	private final IcpBrasilTrust trust;

	private final DocumentStorage storage;

	private final CompanyArchive archive;

	private final IssuerRepository issuerRepository;

	private final CompanyCertificateRepository certificateRepository;

	private final TransactionTemplate transactionTemplate;

	public CertificateDto store(UUID companyId, byte[] pkcs12, String password) {
		DomainGuard.require(pkcs12.length > 0 && pkcs12.length <= MAXIMUM_FILE_BYTES, INVALID, "O arquivo do certificado deve ter até 50 KB.");
		Issuer issuer = issuerRepository.getRequired(companyId);
		A1Credential credential = reader.read(pkcs12, DomainGuard.notNull(password, "A senha do certificado"));
		Cnpj holder = verify(credential, issuer);
		CompanyCertificate certificate = new CompanyCertificate(companyId, archive.folderOf(issuer), credential.certificate(), holder,
				thumbprint(credential));
		WrappedKey key = cipher.newDataKey(certificate.cipherContext());
		byte[] encryptedPassword = cipher.seal(key.plain(), password.getBytes(StandardCharsets.UTF_8), certificate.cipherContext());
		certificate.protect(key, Base64.getEncoder().encodeToString(encryptedPassword));
		storage.put(certificate.getStorageKey(), cipher.seal(key.plain(), pkcs12, certificate.cipherContext()), "application/octet-stream");
		transactionTemplate.executeWithoutResult(status -> activate(certificate));
		archive.refresh(companyId);
		log.info("Certificado da empresa {} atualizado, válido até {}", companyId, certificate.getNotAfter());
		return describe(companyId);
	}

	public CertificateDto describe(UUID companyId) {
		return certificateRepository.describeActive(companyId)
				.orElseThrow(() -> new ResourceNotFoundException("A empresa não tem certificado cadastrado."));
	}

	public List<CertificateDto> findExpiring(int days) {
		return certificateRepository.findExpiringUntil(Instant.now().plus(days, ChronoUnit.DAYS));
	}

	public A1Credential open(UUID companyId) {
		CompanyCertificate certificate = certificateRepository.findActive(companyId)
				.orElseThrow(() -> new DomainRuleViolationException("certificate_missing", "A empresa não tem certificado A1 cadastrado."));
		DomainGuard.require(Instant.now().isBefore(certificate.getNotAfter()), "certificate_expired", "O certificado A1 da empresa venceu.");
		String context = certificate.cipherContext();
		byte[] key = cipher.unwrap(certificate.getWrappedDataKey(), certificate.getMasterKeyId(), context);
		byte[] password = cipher.open(key, Base64.getDecoder().decode(certificate.getEncryptedPassword()), context);
		byte[] pkcs12 = cipher.open(key, storage.get(certificate.getStorageKey()), context);
		return reader.read(pkcs12, new String(password, StandardCharsets.UTF_8));
	}

	private void activate(CompanyCertificate certificate) {
		certificateRepository.findActive(certificate.getCompanyId()).ifPresent(previous -> {
			previous.replace();
			certificateRepository.saveAndFlush(previous);
		});
		certificateRepository.save(certificate);
	}

	private Cnpj verify(A1Credential credential, Issuer issuer) {
		Cnpj holder = reader.holder(credential.certificate());
		DomainGuard.require(holder.root().equals(Cnpj.of(issuer.getCnpj()).root()), "certificate_owner_mismatch",
				"O certificado pertence a outro CNPJ.");
		Instant now = Instant.now();
		DomainGuard.require(now.isBefore(credential.certificate().getNotAfter().toInstant()), "certificate_expired", "O certificado está vencido.");
		DomainGuard.require(now.isAfter(credential.certificate().getNotBefore().toInstant()), INVALID, "O certificado ainda não é válido.");
		trust.requireTrusted(credential);
		return holder;
	}

	private String thumbprint(A1Credential credential) {
		try {
			return Digests.sha256Hex(credential.certificate().getEncoded());
		}
		catch (GeneralSecurityException exception) {
			throw new DomainRuleViolationException(INVALID, "Certificado ilegível.");
		}
	}

}
