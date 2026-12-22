package com.fiscalimplify.fiscalimplify.company.dto;

import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Série padrão, ambiente e, opcionalmente, o próximo número da série.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record NfeSettingRequest(@NotNull @Min(0) @Max(889) Integer defaultSeries, @NotNull FiscalEnvironment environment,
		@Min(1) @Max(999999999) Long nextNumber) {
}
