package com.fiscalimplify.fiscalimplify.taxrule.vo;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

/**
 * ICMS próprio definido pela contabilidade: código, alíquota, redução, diferimento, FECOP (FCP) e crédito do
 * Simples. Percentuais de 0 a 100.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record IcmsDefinition(@NotBlank String code, String baseMode, BigDecimal rate, BigDecimal baseReduction,
		BigDecimal deferralRate, BigDecimal povertyFundRate, BigDecimal simplesCreditRate) {
}
