package com.fiscalimplify.fiscalimplify.invoice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Transportadora.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record CarrierRequest(@NotBlank String document, @NotBlank @Size(max = 60) String name, String stateRegistration,
		@Size(max = 60) String address, @Size(max = 60) String cityName, String state) {
}
