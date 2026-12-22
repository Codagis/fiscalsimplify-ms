package com.fiscalimplify.fiscalimplify.taxrule.vo;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

/**
 * IPI: CST, enquadramento e alíquota.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record IpiDefinition(@NotBlank String cst, @NotBlank String framework, BigDecimal rate) {
}
