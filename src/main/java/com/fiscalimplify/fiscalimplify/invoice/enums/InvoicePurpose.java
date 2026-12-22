package com.fiscalimplify.fiscalimplify.invoice.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Finalidade da nota (finNFe).
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum InvoicePurpose implements DomainEnum {

	NORMAL("Normal", "Venda, remessa e demais operações.", "1"),

	COMPLEMENTARY("Complementar", "Completa valores de uma nota já emitida.", "2"),

	ADJUSTMENT("Ajuste", "Ajuste previsto na legislação.", "3"),

	RETURN("Devolução", "Devolve mercadoria de uma nota anterior.", "4");

	private final String label;

	private final String description;

	private final String code;

	public boolean hasPayment() {
		return this == NORMAL || this == COMPLEMENTARY;
	}

	public boolean requiresReference() {
		return this == COMPLEMENTARY || this == RETURN;
	}

}
