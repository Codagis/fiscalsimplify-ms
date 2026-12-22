package com.fiscalimplify.fiscalimplify.invoice.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Presença do comprador na operação (indPres).
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum BuyerPresence implements DomainEnum {

	NOT_APPLICABLE("Não se aplica", "Nota complementar ou de ajuste.", "0", false),

	IN_PERSON("Presencial", "Venda no estabelecimento.", "1", false),

	INTERNET("Internet", "Venda pela internet.", "2", true),

	PHONE("Teleatendimento", "Venda por telefone.", "3", true),

	IN_PERSON_OFF_SITE("Presencial, fora do estabelecimento", "Venda externa.", "5", false),

	OTHER("Outros", "Outra venda não presencial.", "9", true);

	private final String label;

	private final String description;

	private final String code;

	private final boolean intermediaryRequired;

}
