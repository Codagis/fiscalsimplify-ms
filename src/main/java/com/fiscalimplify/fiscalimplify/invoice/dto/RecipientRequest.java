package com.fiscalimplify.fiscalimplify.invoice.dto;

import com.fiscalimplify.fiscalimplify.company.dto.AddressRequest;
import com.fiscalimplify.fiscalimplify.taxrule.enums.RecipientType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Destinatário da nota.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record RecipientRequest(@NotBlank String document, @NotBlank @Size(max = 60) String name,
		@NotNull RecipientType stateRegistrationIndicator, String stateRegistration, @Email @Size(max = 60) String email,
		@NotNull @Valid AddressRequest address) {
}
