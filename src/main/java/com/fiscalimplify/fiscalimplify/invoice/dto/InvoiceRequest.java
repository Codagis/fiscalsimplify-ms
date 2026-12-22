package com.fiscalimplify.fiscalimplify.invoice.dto;

import com.fiscalimplify.fiscalimplify.invoice.enums.BuyerPresence;
import com.fiscalimplify.fiscalimplify.invoice.enums.InvoicePurpose;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Pedido de emissão da NF-e. O emitente vem do cadastro; a tributação vem das regras ou do item.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record InvoiceRequest(
		@Min(0) @Max(889) Integer series,
		@NotBlank @Size(max = 60) String operationNature,
		@NotNull InvoicePurpose purpose,
		@NotNull BuyerPresence presence,
		@NotNull Boolean finalConsumer,
		@NotNull @Valid RecipientRequest recipient,
		@NotEmpty @Size(max = 990) List<@NotNull @Valid ItemRequest> items,
		@NotNull @Valid FreightRequest freight,
		List<@NotNull @Valid PaymentRequest> payments,
		@PositiveOrZero @Digits(integer = 13, fraction = 2) BigDecimal change,
		@Valid IntermediaryRequest intermediary,
		@Size(max = 99) List<@NotBlank String> referencedAccessKeys,
		@Size(max = 4000) String additionalInfo,
		@Size(max = 100) String externalReference) {

	public InvoiceRequest {
		payments = Optional.ofNullable(payments).orElse(List.of());
		referencedAccessKeys = Optional.ofNullable(referencedAccessKeys).orElse(List.of());
	}

}
