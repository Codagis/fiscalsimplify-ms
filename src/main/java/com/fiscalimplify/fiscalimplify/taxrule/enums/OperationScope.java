package com.fiscalimplify.fiscalimplify.taxrule.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Alcance da operação, calculado pela UF do emitente e do destinatário.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum OperationScope implements DomainEnum {

	INTRASTATE("Interna", "Emitente e destinatário na mesma UF.", "1", "15"),

	INTERSTATE("Interestadual", "Emitente e destinatário em UFs diferentes.", "2", "26");

	private final String label;

	private final String description;

	private final String code;

	private final String cfopFirstDigits;

	public boolean accepts(String cfop) {
		return cfop.matches("[" + cfopFirstDigits + "]\\d{3}");
	}

	public static OperationScope between(BrazilianState origin, BrazilianState destination) {
		if (origin == destination) {
			return INTRASTATE;
		}
		return INTERSTATE;
	}

}
