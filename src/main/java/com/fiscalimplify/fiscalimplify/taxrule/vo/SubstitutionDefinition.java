package com.fiscalimplify.fiscalimplify.taxrule.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * ICMS por substituição tributária: MVA, redução, alíquota interna do destino, FCP e a alíquota própria usada na
 * dedução.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record SubstitutionDefinition(@NotBlank String baseMode, BigDecimal addedValueMargin, BigDecimal baseReduction,
		@NotNull BigDecimal rate, BigDecimal povertyFundRate, @NotNull BigDecimal ownOperationRate) {
}
