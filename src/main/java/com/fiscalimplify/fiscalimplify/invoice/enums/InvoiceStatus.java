package com.fiscalimplify.fiscalimplify.invoice.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.LifecycleEnum;
import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Situação da nota. Em processamento significa que a resposta da SEFAZ ainda precisa ser consultada.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum InvoiceStatus implements LifecycleEnum<InvoiceStatus> {

	SIGNED("Assinada", "Numerada e assinada, ainda não enviada."),

	PROCESSING("Em processamento", "Enviada, sem resposta definitiva."),

	AUTHORIZED("Autorizada", "Aceita pela SEFAZ."),

	REJECTED("Rejeitada", "Recusada. Pode ser corrigida e reenviada com o mesmo número."),

	CANCELLED("Cancelada", "Cancelada na SEFAZ.");

	private final String label;

	private final String description;

	@Override
	public Set<InvoiceStatus> nextStates() {
		return switch (this) {
			case SIGNED -> Set.of(PROCESSING);
			case PROCESSING -> Set.of(PROCESSING, AUTHORIZED, REJECTED, CANCELLED);
			case REJECTED -> Set.of(SIGNED);
			case AUTHORIZED -> Set.of(CANCELLED);
			case CANCELLED -> Set.of();
		};
	}

}
