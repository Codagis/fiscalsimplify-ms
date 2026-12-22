package com.fiscalimplify.fiscalimplify.taxrule.vo;

import java.math.BigDecimal;

/**
 * DIFAL calculado de um item, todo devido à UF de destino.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record DestinationTaxation(BigDecimal base, BigDecimal internalRate, BigDecimal interstateRate, BigDecimal amount,
		RatedTax povertyFund) {
}
