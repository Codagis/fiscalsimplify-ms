package com.fiscalimplify.fiscalimplify.certificate.service;

import com.fiscalimplify.fiscalimplify.certificate.vo.A1Credential;
import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import com.fiscalimplify.fiscalimplify.commons.vo.Cnpj;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Abre o arquivo PKCS#12 e extrai a chave, a cadeia e o CNPJ do titular (OID 2.16.76.1.3.3 da ICP-Brasil, com o
 * nome comum como alternativa).
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
public class A1CertificateReader {

	private static final String INVALID = "invalid_certificate";

	private static final byte[] CNPJ_OID = {0x06, 0x05, 0x60, 0x4C, 0x01, 0x03, 0x03};

	private static final Pattern CNPJ_VALUE = Pattern.compile("[A-Z0-9]{12}\\d{2}");

	private static final Pattern CNPJ_IN_NAME = Pattern.compile("CN=[^,]*:([A-Z0-9]{12}\\d{2})(?:,|$)");

	public A1Credential read(byte[] pkcs12, String password) {
		try {
			KeyStore store = KeyStore.getInstance("PKCS12");
			store.load(new ByteArrayInputStream(pkcs12), password.toCharArray());
			String alias = Collections.list(store.aliases()).stream()
					.filter(candidate -> isKey(store, candidate))
					.findFirst()
					.orElseThrow(() -> new DomainRuleViolationException(INVALID, "O arquivo não contém a chave privada."));
			List<X509Certificate> chain = Arrays.stream(store.getCertificateChain(alias)).map(X509Certificate.class::cast).toList();
			return new A1Credential((PrivateKey) store.getKey(alias, password.toCharArray()), chain.getFirst(), chain);
		}
		catch (GeneralSecurityException | IOException exception) {
			throw new DomainRuleViolationException(INVALID, "Certificado inválido ou senha incorreta.");
		}
	}

	public Cnpj holder(X509Certificate certificate) {
		return fromAlternativeName(certificate)
				.or(() -> fromSubject(certificate))
				.map(Cnpj::of)
				.orElseThrow(() -> new DomainRuleViolationException(INVALID, "O certificado não é um e-CNPJ: CNPJ do titular não encontrado."));
	}

	private Optional<String> fromAlternativeName(X509Certificate certificate) {
		byte[] extension = certificate.getExtensionValue("2.5.29.17");
		if (extension == null) {
			return Optional.empty();
		}
		String content = new String(extension, StandardCharsets.ISO_8859_1);
		int position = content.indexOf(new String(CNPJ_OID, StandardCharsets.ISO_8859_1));
		if (position < 0) {
			return Optional.empty();
		}
		int start = position + CNPJ_OID.length;
		Matcher matcher = CNPJ_VALUE.matcher(content.substring(start, Math.min(content.length(), start + 24)));
		return Optional.of(matcher).filter(Matcher::find).map(Matcher::group);
	}

	private Optional<String> fromSubject(X509Certificate certificate) {
		Matcher matcher = CNPJ_IN_NAME.matcher(certificate.getSubjectX500Principal().getName());
		return Optional.of(matcher).filter(Matcher::find).map(found -> found.group(1));
	}

	private boolean isKey(KeyStore store, String alias) {
		try {
			return store.isKeyEntry(alias);
		}
		catch (GeneralSecurityException exception) {
			return false;
		}
	}

}
