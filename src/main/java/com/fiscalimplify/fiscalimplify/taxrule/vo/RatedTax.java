package com.fiscalimplify.fiscalimplify.taxrule.vo;

import java.math.BigDecimal;

/**
 * Um tributo calculado: base, alíquota e valor.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record RatedTax(BigDecimal base, BigDecimal rate, BigDecimal amount) {

	public static final RatedTax NONE = new RatedTax(Percentages.zero(), Percentages.zero(), Percentages.zero());

	public static RatedTax of(BigDecimal base, BigDecimal rate) {
		return new RatedTax(base, Percentages.orZero(rate), Percentages.of(base, rate));
	}

}
