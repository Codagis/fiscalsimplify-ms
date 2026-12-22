package com.fiscalimplify.fiscalimplify.security.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Ativação ou desativação de uma aplicação consumidora.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record ApiClientStatusRequest(@NotNull Boolean active) {
}
