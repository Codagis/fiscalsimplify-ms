package com.fiscalimplify.fiscalimplify.taxrule.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Relação do destinatário com o ICMS (indIEDest).
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum RecipientType implements DomainEnum {

	TAXPAYER("Contribuinte", "Tem Inscrição Estadual ativa.", "1"),

	EXEMPT("Contribuinte isento", "Contribuinte dispensado de Inscrição Estadual.", "2"),

	NON_TAXPAYER("Não contribuinte", "Consumidor ou empresa sem Inscrição Estadual.", "9");

	private final String label;

	private final String description;

	private final String code;

}
