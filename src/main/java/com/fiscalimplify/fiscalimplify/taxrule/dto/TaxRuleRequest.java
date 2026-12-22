package com.fiscalimplify.fiscalimplify.taxrule.dto;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.taxrule.enums.OperationScope;
import com.fiscalimplify.fiscalimplify.taxrule.enums.RecipientType;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Nova regra tributária. Informe o código do produto ou o NCM.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record TaxRuleRequest(@Size(max = 60) String productCode, String ncm, @NotNull OperationScope operationScope,
		@NotNull RecipientType recipientType, BrazilianState destinationState, @NotNull LocalDate validFrom, LocalDate validTo,
		@NotNull @Valid TaxDefinition definition) {
}
