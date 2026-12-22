package com.fiscalimplify.fiscalimplify.invoice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Item da nota original que está sendo devolvido.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record ItemReferenceRequest(@NotBlank String accessKey, @Min(1) @Max(990) Integer itemNumber) {
}
