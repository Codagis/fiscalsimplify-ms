package com.fiscalimplify.fiscalimplify.invoice.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Volumes transportados.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record VolumeRequest(@Positive Long quantity, @Size(max = 60) String species,
		@PositiveOrZero @Digits(integer = 12, fraction = 3) BigDecimal netWeight,
		@PositiveOrZero @Digits(integer = 12, fraction = 3) BigDecimal grossWeight) {
}
