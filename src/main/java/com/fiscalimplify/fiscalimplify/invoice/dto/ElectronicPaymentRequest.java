package com.fiscalimplify.fiscalimplify.invoice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados da transação eletrônica. Integrado significa que o pagamento está ligado ao sistema emissor.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record ElectronicPaymentRequest(@NotNull Boolean integrated, String institutionCnpj, String brandCode,
		@Size(max = 128) String authorization) {
}
