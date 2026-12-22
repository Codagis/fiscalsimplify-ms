package com.fiscalimplify.fiscalimplify.invoice.dto;

import com.fiscalimplify.fiscalimplify.invoice.enums.FreightMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

/**
 * Frete, seguro e outras despesas do total da nota, rateados entre os itens pelo valor de cada um.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record FreightRequest(@NotNull FreightMode mode,
		@PositiveOrZero @Digits(integer = 13, fraction = 2) BigDecimal amount,
		@PositiveOrZero @Digits(integer = 13, fraction = 2) BigDecimal insurance,
		@PositiveOrZero @Digits(integer = 13, fraction = 2) BigDecimal otherExpenses,
		@Valid CarrierRequest carrier, @Valid VolumeRequest volume) {
}
