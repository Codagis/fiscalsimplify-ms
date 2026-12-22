package com.fiscalimplify.fiscalimplify.commons.vo;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Chave de acesso de 44 posições da NF-e. O dígito verificador usa módulo 11 com o valor ASCII menos 48, para
 * aceitar CNPJ alfanumérico.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record AccessKey(String value) {

	private static final int BASE_LENGTH = 43;

	private static final SecureRandom RANDOM = new SecureRandom();

	public AccessKey {
		DomainGuard.matches(value, "\\d{6}[A-Z0-9]{12}\\d{26}", "Chave de acesso inválida.");
		DomainGuard.require(checkDigit(value.substring(0, BASE_LENGTH)) == value.charAt(BASE_LENGTH) - '0',
				"invalid_access_key", "O dígito verificador da chave de acesso não confere.");
	}

	public static AccessKey of(String value) {
		return new AccessKey(value);
	}

	public static AccessKey generate(BrazilianState state, OffsetDateTime issuedAt, Cnpj issuer, String model, int series,
			long number, String emissionType) {
		String base = state.getIbgeCode() + issuedAt.format(DateTimeFormatter.ofPattern("yyMM")) + issuer.value() + model
				+ String.format("%03d%09d", series, number) + emissionType + randomCode(number);
		return new AccessKey(base + checkDigit(base));
	}

	public String numericCode() {
		return value.substring(35, BASE_LENGTH);
	}

	public String verifier() {
		return value.substring(BASE_LENGTH);
	}

	private static String randomCode(long number) {
		return Stream.generate(() -> RANDOM.nextInt(100_000_000))
				.filter(code -> code != number)
				.map(code -> String.format("%08d", code))
				.filter(code -> code.chars().distinct().count() > 1)
				.findFirst()
				.orElseThrow();
	}

	private static int checkDigit(String base) {
		int sum = IntStream.range(0, base.length())
				.map(position -> (base.charAt(position) - '0') * (2 + (base.length() - 1 - position) % 8))
				.sum();
		int digit = 11 - sum % 11;
		if (digit > 9) {
			return 0;
		}
		return digit;
	}

}
