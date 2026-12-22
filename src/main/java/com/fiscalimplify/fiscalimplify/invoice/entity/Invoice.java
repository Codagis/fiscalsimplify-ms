package com.fiscalimplify.fiscalimplify.invoice.entity;

import com.fiscalimplify.fiscalimplify.commons.crypto.Digests;
import com.fiscalimplify.fiscalimplify.commons.entity.AuditableEntity;
import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.commons.exception.ExternalServiceException;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.invoice.enums.InvoiceStatus;
import com.fiscalimplify.fiscalimplify.invoice.vo.CalculatedInvoice;
import com.fiscalimplify.fiscalimplify.invoice.vo.SignedInvoice;
import com.fiscalimplify.fiscalimplify.sefaz.vo.SefazReply;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Nota fiscal emitida. Guarda chave, número, situação e, enquanto o arquivo não chega ao armazenamento, o próprio
 * XML.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Entity
@Table(name = "invoice", uniqueConstraints = {
		@UniqueConstraint(name = "uq_invoice_number", columnNames = {"company_id", "model", "series", "number", "environment"}),
		@UniqueConstraint(name = "uq_invoice_access_key", columnNames = "access_key")
}, indexes = {
		@Index(name = "ux_invoice_idempotency", columnList = "company_id, api_client_id, idempotency_key"),
		@Index(name = "ix_invoice_company_issued", columnList = "company_id, issued_at"),
		@Index(name = "ix_invoice_company_status", columnList = "company_id, status")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Invoice extends AuditableEntity {

	private static final int MESSAGE_LENGTH = 255;

	@Column(name = "company_id", nullable = false, updatable = false)
	private UUID companyId;

	@Column(name = "api_client_id", updatable = false)
	private UUID apiClientId;

	@Column(name = "idempotency_key", nullable = false, length = 100, updatable = false)
	private String idempotencyKey;

	@Column(name = "request_hash", nullable = false, length = 64, updatable = false)
	private String requestHash;

	@Column(name = "external_reference", length = 100)
	private String externalReference;

	@Column(name = "model", nullable = false, length = 2)
	private String model;

	@Column(name = "series", nullable = false)
	private int series;

	@Column(name = "number", nullable = false)
	private long number;

	@Enumerated(EnumType.STRING)
	@Column(name = "environment", nullable = false, length = 12)
	private FiscalEnvironment environment;

	@Column(name = "access_key", nullable = false, length = 44)
	private String accessKey;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 12)
	private InvoiceStatus status;

	@Column(name = "number_blocked", nullable = false)
	private boolean numberBlocked;

	@Column(name = "issued_at", nullable = false)
	private Instant issuedAt;

	@Column(name = "recipient_document", nullable = false, length = 14)
	private String recipientDocument;

	@Column(name = "recipient_name", nullable = false, length = 60)
	private String recipientName;

	@Column(name = "total_amount", nullable = false, precision = 15, scale = 2)
	private BigDecimal totalAmount;

	@Column(name = "status_code", length = 3)
	private String statusCode;

	@Column(name = "status_message", length = MESSAGE_LENGTH)
	private String statusMessage;

	@Column(name = "protocol", length = 17)
	private String protocol;

	@Column(name = "authorized_at")
	private Instant authorizedAt;

	@Column(name = "digest_value", nullable = false, length = 28)
	private String digestValue;

	@Column(name = "pending_xml", columnDefinition = "text")
	private String pendingXml;

	@Column(name = "storage_pending", nullable = false)
	private boolean storagePending;

	@Column(name = "xml_storage_key", length = 300)
	private String xmlStorageKey;

	@Column(name = "xml_sha256", length = 64)
	private String xmlSha256;

	@Column(name = "xml_size")
	private Long xmlSize;

	public Invoice(UUID companyId, UUID apiClientId, String idempotencyKey, String requestHash, String model, int series, long number) {
		this.companyId = DomainGuard.notNull(companyId, "A empresa");
		this.apiClientId = apiClientId;
		this.idempotencyKey = DomainGuard.text(idempotencyKey, 100, "O Idempotency-Key");
		this.requestHash = requestHash;
		this.model = model;
		this.series = series;
		this.number = number;
	}

	public void sign(CalculatedInvoice invoice, SignedInvoice signed) {
		if (status != null) {
			DomainGuard.require(!numberBlocked, "number_blocked", "O número desta nota não pode ser reutilizado. Emita uma nota nova.");
			status.transitionTo(InvoiceStatus.SIGNED);
		}
		this.status = InvoiceStatus.SIGNED;
		this.environment = invoice.environment();
		this.externalReference = invoice.request().externalReference();
		this.issuedAt = invoice.issuedAt().toInstant();
		this.recipientDocument = invoice.request().recipient().document().toUpperCase(Locale.ROOT).replaceAll("[./\\s-]", "");
		this.recipientName = invoice.request().recipient().name().trim();
		this.totalAmount = invoice.totals().total();
		this.accessKey = signed.accessKey().value();
		this.digestValue = signed.digestValue();
		this.pendingXml = signed.xml();
		this.statusCode = null;
		this.statusMessage = null;
	}

	public void startTransmission() {
		this.status = status.transitionTo(InvoiceStatus.PROCESSING);
	}

	public void authorize(SefazReply reply, String processedXml) {
		requireSameDocument(reply);
		this.status = status.transitionTo(InvoiceStatus.AUTHORIZED);
		this.protocol = reply.protocol();
		this.authorizedAt = reply.receivedAt();
		this.pendingXml = processedXml;
		this.storagePending = true;
		note(reply);
	}

	public void reject(SefazReply reply, boolean blocksNumber) {
		this.status = status.transitionTo(InvoiceStatus.REJECTED);
		this.numberBlocked = blocksNumber;
		this.pendingXml = null;
		note(reply);
	}

	public void registerCancellation(SefazReply reply) {
		this.status = status.transitionTo(InvoiceStatus.CANCELLED);
		this.protocol = reply.protocol();
		note(reply);
	}

	public void note(SefazReply reply) {
		this.statusCode = Optional.ofNullable(reply.statusCode()).filter(code -> code.length() == 3).orElse(null);
		this.statusMessage = reply.message().substring(0, Math.min(reply.message().length(), MESSAGE_LENGTH));
	}

	public String storageKey() {
		OffsetDateTime date = issuedAt.atOffset(java.time.ZoneOffset.UTC);
		return "xml/%s/%s/%d/%02d/%s-procNFe.xml".formatted(companyId, environment.name().toLowerCase(Locale.ROOT), date.getYear(),
				date.getMonthValue(), accessKey);
	}

	public void markStored(String key, byte[] content) {
		this.xmlStorageKey = key;
		this.xmlSha256 = Digests.sha256Hex(content);
		this.xmlSize = (long) content.length;
		this.storagePending = false;
		this.pendingXml = null;
	}

	private void requireSameDocument(SefazReply reply) {
		boolean sameDocument = accessKey.equals(reply.accessKey()) && (reply.digestValue() == null || digestValue.equals(reply.digestValue()));
		if (!sameDocument) {
			throw new ExternalServiceException("sefaz_protocol_mismatch",
					"O protocolo devolvido pela SEFAZ não corresponde ao XML desta nota. Procure o suporte.", null);
		}
	}

}
