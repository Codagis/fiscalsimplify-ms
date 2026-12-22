package com.fiscalimplify.fiscalimplify.invoice.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Meio de pagamento (tPag).
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum PaymentMethod implements DomainEnum {

	CASH("Dinheiro", "01", false),

	CHECK("Cheque", "02", false),

	CREDIT_CARD("Cartão de crédito", "03", true),

	DEBIT_CARD("Cartão de débito", "04", true),

	STORE_CREDIT("Crédito da loja", "05", false),

	BANK_SLIP("Boleto bancário", "15", false),

	BANK_DEPOSIT("Depósito bancário", "16", false),

	PIX("Pix dinâmico", "17", true),

	BANK_TRANSFER("Transferência ou carteira digital", "18", false),

	PIX_STATIC("Pix estático", "20", false),

	NONE("Sem pagamento", "90", false),

	OTHER("Outros", "99", false);

	private final String label;

	private final String code;

	private final boolean electronic;

	@Override
	public String getDescription() {
		return "Código " + code + ".";
	}

}
