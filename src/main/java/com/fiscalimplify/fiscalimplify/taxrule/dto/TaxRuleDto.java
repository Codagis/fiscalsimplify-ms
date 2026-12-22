package com.fiscalimplify.fiscalimplify.taxrule.dto;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.taxrule.enums.OperationScope;
import com.fiscalimplify.fiscalimplify.taxrule.enums.RecipientType;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxDefinition;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Regra tributária e os avisos da revisão automática.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record TaxRuleDto(UUID id, String productCode, String ncm, OperationScope operationScope, RecipientType recipientType,
		BrazilianState destinationState, LocalDate validFrom, LocalDate validTo, TaxDefinition definition, List<String> warnings) {
}
