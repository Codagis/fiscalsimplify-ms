package com.fiscalimplify.fiscalimplify.invoice.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Unidade tributável, quando é diferente da unidade de venda.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record TaxableUnitRequest(@NotBlank @Size(max = 6) String unit,
		@NotNull @Positive @Digits(integer = 11, fraction = 4) BigDecimal quantity,
		@NotNull @PositiveOrZero @Digits(integer = 11, fraction = 10) BigDecimal unitPrice, String gtin) {
}
