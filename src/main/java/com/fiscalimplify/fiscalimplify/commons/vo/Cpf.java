package com.fiscalimplify.fiscalimplify.commons.vo;

import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import java.util.stream.IntStream;

/**
 * CPF com os dois dígitos verificadores conferidos.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record Cpf(String value) {

	public Cpf {
		value = DomainGuard.notBlank(value, "O CPF").replaceAll("[.\\s-]", "");
		DomainGuard.require(isValid(value), "invalid_cpf", "CPF inválido.");
	}

	public static Cpf of(String value) {
		return new Cpf(value);
	}

	private static boolean isValid(String candidate) {
		if (!candidate.matches("\\d{11}") || candidate.chars().distinct().count() == 1) {
			return false;
		}
		return checkDigit(candidate, 9) == candidate.charAt(9) - '0'
				&& checkDigit(candidate, 10) == candidate.charAt(10) - '0';
	}

	private static int checkDigit(String candidate, int length) {
		int sum = IntStream.range(0, length)
				.map(position -> (candidate.charAt(position) - '0') * (length + 1 - position))
				.sum();
		return sum * 10 % 11 % 10;
	}

}
