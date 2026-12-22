package com.fiscalimplify.fiscalimplify.taxrule.vo;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.company.enums.TaxRegime;
import com.fiscalimplify.fiscalimplify.taxrule.enums.OperationScope;
import com.fiscalimplify.fiscalimplify.taxrule.enums.RecipientType;
import java.time.LocalDate;

/**
 * Situação da operação que muda o cálculo: regime do emitente, UFs, destinatário, consumidor final e data.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record TaxContext(TaxRegime regime, String ibsCbsRegimeCode, Boolean icmsBaseIncludesIbsCbs, BrazilianState originState,
		BrazilianState destinationState, RecipientType recipientType, boolean finalConsumer, LocalDate issueDate) {

	private static final int CONTRIBUTIONS_END_YEAR = 2027;

	public OperationScope scope() {
		return OperationScope.between(originState, destinationState);
	}

	public boolean hasContributions() {
		return issueDate.getYear() < CONTRIBUTIONS_END_YEAR;
	}

	public boolean isPriceInclusiveOfIbsCbs() {
		return issueDate.getYear() >= CONTRIBUTIONS_END_YEAR;
	}

	public boolean owesDestinationDifference() {
		return scope() == OperationScope.INTERSTATE && recipientType == RecipientType.NON_TAXPAYER && finalConsumer
				&& !regime.isSimplesCodes();
	}

}
