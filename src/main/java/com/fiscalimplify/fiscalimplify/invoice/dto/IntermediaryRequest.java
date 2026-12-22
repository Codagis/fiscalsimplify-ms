package com.fiscalimplify.fiscalimplify.invoice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Marketplace ou intermediador da venda.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record IntermediaryRequest(@NotBlank String cnpj, @NotBlank @Size(min = 2, max = 60) String sellerId) {
}
