package com.fiscalimplify.fiscalimplify.security.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Cadastro de uma aplicação consumidora.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record ApiClientRequest(@NotBlank @Size(max = 100) String clientId, @NotBlank @Size(max = 120) String name) {
}
