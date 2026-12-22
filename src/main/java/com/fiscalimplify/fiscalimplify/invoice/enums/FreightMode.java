package com.fiscalimplify.fiscalimplify.invoice.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Responsável pelo frete (modFrete).
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum FreightMode implements DomainEnum {

	SENDER("Por conta do remetente", "CIF.", "0"),

	RECIPIENT("Por conta do destinatário", "FOB.", "1"),

	THIRD_PARTY("Por conta de terceiros", "Contratado por terceiros.", "2"),

	SENDER_VEHICLE("Transporte próprio do remetente", "Veículo do remetente.", "3"),

	RECIPIENT_VEHICLE("Transporte próprio do destinatário", "Veículo do destinatário.", "4"),

	NO_FREIGHT("Sem frete", "Não há transporte.", "9");

	private final String label;

	private final String description;

	private final String code;

}
