package com.fiscalimplify.fiscalimplify.taxrule.vo;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

/**
 * IBS e CBS: CST, classificação, alíquotas do regime regular (com redução) e alíquotas efetivas do Simples, quando
 * for o caso.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record IbsCbsDefinition(@NotBlank String cst, @NotBlank String classification, BigDecimal ibsStateRate,
		BigDecimal ibsCityRate, BigDecimal cbsRate, BigDecimal ibsReduction, BigDecimal cbsReduction,
		BigDecimal simplesIbsRate, BigDecimal simplesCbsRate) {

	public boolean hasRegularTax() {
		return ibsStateRate != null;
	}

	public boolean hasSimplesTax() {
		return simplesCbsRate != null;
	}

}
