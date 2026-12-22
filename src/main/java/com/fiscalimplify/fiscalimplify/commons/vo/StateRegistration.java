package com.fiscalimplify.fiscalimplify.commons.vo;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import java.util.stream.IntStream;

/**
 * Inscrição Estadual. Para o Ceará confere o dígito verificador (módulo 11); para as demais UFs confere só o
 * formato, e a SEFAZ faz a validação final.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record StateRegistration(String value, BrazilianState state) {

	private static final String INVALID = "invalid_state_registration";

	public StateRegistration {
		DomainGuard.notNull(state, "A UF da Inscrição Estadual");
		value = DomainGuard.notBlank(value, "A Inscrição Estadual").replaceAll("[./\\s-]", "");
		DomainGuard.require(value.matches("\\d{2,14}"), INVALID, "Inscrição Estadual inválida.");
		DomainGuard.require(state != BrazilianState.CE || isValidForCeara(value), INVALID,
				"Inscrição Estadual inválida para o Ceará: confira os 9 dígitos do CGF.");
	}

	public static StateRegistration of(String value, BrazilianState state) {
		return new StateRegistration(value, state);
	}

	private static boolean isValidForCeara(String candidate) {
		if (!candidate.matches("\\d{9}")) {
			return false;
		}
		int sum = IntStream.range(0, 8).map(position -> (candidate.charAt(position) - '0') * (9 - position)).sum();
		int digit = 11 - sum % 11;
		return digit % 11 % 10 == candidate.charAt(8) - '0';
	}

}
