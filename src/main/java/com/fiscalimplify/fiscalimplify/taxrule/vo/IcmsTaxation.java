package com.fiscalimplify.fiscalimplify.taxrule.vo;

import com.fiscalimplify.fiscalimplify.taxrule.enums.IcmsGroup;
import java.math.BigDecimal;

/**
 * ICMS calculado de um item: próprio, FECOP, diferimento, substituição e crédito do Simples.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record IcmsTaxation(IcmsGroup group, RatedTax own, BigDecimal operationAmount, BigDecimal deferredAmount,
		RatedTax povertyFund, RatedTax substitution, RatedTax substitutionPovertyFund, RatedTax simplesCredit) {
}
