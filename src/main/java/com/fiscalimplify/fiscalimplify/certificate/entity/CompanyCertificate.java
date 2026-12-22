package com.fiscalimplify.fiscalimplify.certificate.entity;

import com.fiscalimplify.fiscalimplify.certificate.enums.CertificateStatus;
import com.fiscalimplify.fiscalimplify.certificate.vo.CompanyFolder;
import com.fiscalimplify.fiscalimplify.certificate.vo.WrappedKey;
import com.fiscalimplify.fiscalimplify.commons.entity.AuditableEntity;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.commons.vo.Cnpj;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Registro do certificado A1 de uma empresa. O arquivo cifrado fica no armazenamento; aqui ficam só os metadados,
 * a senha cifrada e a chave de dados cifrada.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Entity
@Table(name = "company_certificate", indexes = {
		@Index(name = "ux_company_certificate_active", columnList = "company_id"),
		@Index(name = "ix_company_certificate_not_after", columnList = "not_after")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CompanyCertificate extends AuditableEntity {

	@Column(name = "company_id", nullable = false, updatable = false)
	private UUID companyId;

	@Column(name = "storage_key", nullable = false, length = 300)
	private String storageKey;

	@Column(name = "wrapped_data_key", nullable = false, length = 200)
	private String wrappedDataKey;

	@Column(name = "encrypted_password", nullable = false, length = 400)
	private String encryptedPassword;

	@Column(name = "master_key_id", nullable = false, length = 16)
	private String masterKeyId;

	@Column(name = "subject", nullable = false, length = 500)
	private String subject;

	@Column(name = "document", nullable = false, length = 14)
	private String document;

	@Column(name = "not_before", nullable = false)
	private Instant notBefore;

	@Column(name = "not_after", nullable = false)
	private Instant notAfter;

	@Column(name = "thumbprint_sha256", nullable = false, length = 64)
	private String thumbprint;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private CertificateStatus status;

	public CompanyCertificate(UUID companyId, CompanyFolder folder, X509Certificate certificate, Cnpj holder, String thumbprint) {
		this.companyId = DomainGuard.notNull(companyId, "A empresa");
		this.storageKey = folder.certificateKey(getId());
		String name = certificate.getSubjectX500Principal().getName();
		this.subject = name.substring(0, Math.min(name.length(), 500));
		this.document = holder.value();
		this.notBefore = certificate.getNotBefore().toInstant();
		this.notAfter = certificate.getNotAfter().toInstant();
		this.thumbprint = thumbprint;
		this.status = CertificateStatus.ACTIVE;
	}

	public void protect(WrappedKey key, String encryptedPassword) {
		this.wrappedDataKey = key.wrapped();
		this.masterKeyId = key.masterKeyId();
		this.encryptedPassword = encryptedPassword;
	}

	public void replace() {
		this.status = status.transitionTo(CertificateStatus.REPLACED);
	}

	public String cipherContext() {
		return companyId + ":" + getId();
	}

}
