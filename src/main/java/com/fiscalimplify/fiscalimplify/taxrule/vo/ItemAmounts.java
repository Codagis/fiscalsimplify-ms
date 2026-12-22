package com.fiscalimplify.fiscalimplify.taxrule.vo;

import java.math.BigDecimal;

/**
 * Valores do item que formam as bases: bruto, desconto, frete, seguro e outras despesas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record ItemAmounts(BigDecimal gross, BigDecimal discount, BigDecimal freight, BigDecimal insurance, BigDecimal other) {

	public BigDecimal operationValue() {
		return gross.subtract(discount).add(freight).add(insurance).add(other);
	}

}
