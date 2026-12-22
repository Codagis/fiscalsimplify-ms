package com.fiscalimplify.fiscalimplify.invoice.service;

import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.taxrule.vo.Percentages;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Rateia um valor total entre os itens na proporção do valor de cada um. O último item recebe a diferença de
 * centavos.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Apportionment {

	private static final int PRECISION = 12;

	public static List<BigDecimal> distribute(BigDecimal total, List<BigDecimal> weights) {
		BigDecimal amount = Percentages.money(Percentages.orZero(total));
		BigDecimal weightSum = weights.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
		DomainGuard.require(amount.signum() == 0 || weightSum.signum() > 0, "invalid_apportionment",
				"Não é possível ratear frete ou despesas entre itens sem valor.");
		List<BigDecimal> shares = new ArrayList<>();
		BigDecimal accumulatedWeight = BigDecimal.ZERO;
		BigDecimal distributed = Percentages.zero();
		for (BigDecimal weight : weights) {
			accumulatedWeight = accumulatedWeight.add(weight);
			BigDecimal reached = share(amount, accumulatedWeight, weightSum);
			shares.add(reached.subtract(distributed));
			distributed = reached;
		}
		return List.copyOf(shares);
	}

	private static BigDecimal share(BigDecimal amount, BigDecimal weight, BigDecimal weightSum) {
		if (amount.signum() == 0) {
			return Percentages.zero();
		}
		return Percentages.money(amount.multiply(weight).divide(weightSum, PRECISION, RoundingMode.HALF_UP));
	}

}
