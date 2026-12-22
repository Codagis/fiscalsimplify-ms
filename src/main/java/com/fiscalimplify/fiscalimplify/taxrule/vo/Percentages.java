package com.fiscalimplify.fiscalimplify.taxrule.vo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Contas com percentuais. Valores monetários têm 2 casas e arredondamento HALF_UP, dentro da tolerância de um
 * centavo da SEFAZ.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Percentages {

	private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

	private static final int PRECISION = 12;

	public static BigDecimal zero() {
		return BigDecimal.ZERO.setScale(2);
	}

	public static BigDecimal orZero(BigDecimal value) {
		return Optional.ofNullable(value).orElseGet(Percentages::zero);
	}

	public static BigDecimal money(BigDecimal value) {
		return value.setScale(2, RoundingMode.HALF_UP);
	}

	public static BigDecimal of(BigDecimal base, BigDecimal rate) {
		return money(base.multiply(orZero(rate)).divide(HUNDRED, PRECISION, RoundingMode.HALF_UP));
	}

	public static BigDecimal reduce(BigDecimal base, BigDecimal reduction) {
		return money(base.multiply(HUNDRED.subtract(orZero(reduction))).divide(HUNDRED, PRECISION, RoundingMode.HALF_UP));
	}

	public static BigDecimal reduceRate(BigDecimal rate, BigDecimal reduction) {
		return orZero(rate).multiply(HUNDRED.subtract(orZero(reduction))).divide(HUNDRED, 4, RoundingMode.HALF_UP);
	}

	public static BigDecimal increase(BigDecimal base, BigDecimal margin) {
		return money(base.multiply(HUNDRED.add(orZero(margin))).divide(HUNDRED, PRECISION, RoundingMode.HALF_UP));
	}

	public static BigDecimal withTaxIncluded(BigDecimal net, BigDecimal rate) {
		return money(net.multiply(HUNDRED).divide(HUNDRED.subtract(orZero(rate)), PRECISION, RoundingMode.HALF_UP));
	}

	public static BigDecimal withoutTaxOnTop(BigDecimal gross, BigDecimal rate) {
		return money(gross.multiply(HUNDRED).divide(HUNDRED.add(orZero(rate)), PRECISION, RoundingMode.HALF_UP));
	}

}
