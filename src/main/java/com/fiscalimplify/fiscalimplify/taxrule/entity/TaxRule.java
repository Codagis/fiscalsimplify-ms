package com.fiscalimplify.fiscalimplify.taxrule.entity;

import com.fiscalimplify.fiscalimplify.commons.entity.AuditableEntity;
import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.taxrule.enums.OperationScope;
import com.fiscalimplify.fiscalimplify.taxrule.enums.RecipientType;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxDefinition;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.util.StringUtils;

/**
 * Regra tributária de uma empresa para um produto ou NCM, com vigência. Regra encerrada continua no banco, porque
 * explica notas já emitidas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Entity
@Table(name = "tax_rule", indexes = {
		@Index(name = "ix_tax_rule_product", columnList = "company_id, product_code, valid_from"),
		@Index(name = "ix_tax_rule_ncm", columnList = "company_id, ncm, valid_from")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TaxRule extends AuditableEntity {

	@Column(name = "company_id", nullable = false, updatable = false)
	private UUID companyId;

	@Column(name = "product_code", length = 60)
	private String productCode;

	@Column(name = "ncm", length = 8)
	private String ncm;

	@Enumerated(EnumType.STRING)
	@Column(name = "operation_scope", nullable = false, length = 12)
	private OperationScope operationScope;

	@Enumerated(EnumType.STRING)
	@Column(name = "recipient_type", nullable = false, length = 14)
	private RecipientType recipientType;

	@Enumerated(EnumType.STRING)
	@Column(name = "destination_state", length = 2)
	private BrazilianState destinationState;

	@Column(name = "valid_from", nullable = false)
	private LocalDate validFrom;

	@Column(name = "valid_to")
	private LocalDate validTo;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "definition", nullable = false)
	private TaxDefinition definition;

	public TaxRule(UUID companyId, String productCode, String ncm, OperationScope scope, RecipientType recipientType,
			BrazilianState destinationState, LocalDate validFrom, LocalDate validTo, TaxDefinition definition) {
		DomainGuard.require(StringUtils.hasText(productCode) != StringUtils.hasText(ncm), "invalid_tax_rule_target",
				"Informe o código do produto ou o NCM, nunca os dois.");
		DomainGuard.require(ncm == null || ncm.matches("\\d{8}"), "invalid_ncm", "O NCM deve ter 8 dígitos.");
		this.companyId = DomainGuard.notNull(companyId, "A empresa");
		this.productCode = DomainGuard.optionalText(productCode, 60, "O código do produto");
		this.ncm = ncm;
		this.operationScope = DomainGuard.notNull(scope, "O alcance da operação");
		this.recipientType = DomainGuard.notNull(recipientType, "O tipo de destinatário");
		this.destinationState = destinationState;
		this.validFrom = DomainGuard.notNull(validFrom, "O início da vigência");
		this.definition = DomainGuard.notNull(definition, "A tributação");
		Optional.ofNullable(validTo).ifPresent(this::closeAt);
	}

	public void closeAt(LocalDate lastDay) {
		DomainGuard.require(!lastDay.isBefore(validFrom), "invalid_validity", "O fim da vigência não pode ser anterior ao início.");
		this.validTo = lastDay;
	}

}
