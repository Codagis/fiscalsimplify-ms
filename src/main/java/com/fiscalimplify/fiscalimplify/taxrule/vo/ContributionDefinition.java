package com.fiscalimplify.fiscalimplify.taxrule.vo;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

/**
 * PIS ou COFINS: CST, alíquota e se o ICMS sai da base.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record ContributionDefinition(@NotBlank String cst, BigDecimal rate, Boolean icmsExcludedFromBase) {
}
