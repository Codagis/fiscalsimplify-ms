package com.fiscalimplify.fiscalimplify.taxrule.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * Último dia de vigência de uma regra.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record CloseTaxRuleRequest(@NotNull LocalDate lastDay) {
}
