package com.fiscalimplify.fiscalimplify.commons.vo;

import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * CNPJ numérico ou alfanumérico (NT Conjunta 2025.001), com os dois dígitos verificadores conferidos. Letras valem
 * o código ASCII menos 48.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record Cnpj(String value) {

	private static final int[] FIRST_WEIGHTS = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

	private static final int[] SECOND_WEIGHTS = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

	public Cnpj {
		value = DomainGuard.notBlank(value, "O CNPJ").toUpperCase(Locale.ROOT).replaceAll("[./\\s-]", "");
		DomainGuard.require(isValid(value), "invalid_cnpj", "CNPJ inválido.");
	}

	public static Cnpj of(String value) {
		return new Cnpj(value);
	}

	public String root() {
		return value.substring(0, 8);
	}

	private static boolean isValid(String candidate) {
		if (!candidate.matches("[A-Z0-9]{12}\\d{2}") || candidate.chars().distinct().count() == 1) {
			return false;
		}
		return checkDigit(candidate, FIRST_WEIGHTS) == candidate.charAt(12) - '0'
				&& checkDigit(candidate, SECOND_WEIGHTS) == candidate.charAt(13) - '0';
	}

	private static int checkDigit(String candidate, int[] weights) {
		int remainder = IntStream.range(0, weights.length)
				.map(position -> (candidate.charAt(position) - '0') * weights[position])
				.sum() % 11;
		if (remainder < 2) {
			return 0;
		}
		return 11 - remainder;
	}

}
