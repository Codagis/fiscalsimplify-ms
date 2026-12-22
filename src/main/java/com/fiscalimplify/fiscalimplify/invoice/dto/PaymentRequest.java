package com.fiscalimplify.fiscalimplify.invoice.dto;

import com.fiscalimplify.fiscalimplify.invoice.enums.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Pagamento da nota. Cartão e Pix dinâmico aceitam os dados da transação.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record PaymentRequest(@NotNull PaymentMethod method, @NotNull @PositiveOrZero @Digits(integer = 13, fraction = 2) BigDecimal amount,
		Boolean installment, @Size(max = 60) String description, @Valid ElectronicPaymentRequest electronic) {
}
