package com.fiscalimplify.fiscalimplify.commons.validation;

import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.util.StringUtils;

/**
 * Verificações de pré-condição usadas no início dos métodos de domínio e nos construtores de value objects.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DomainGuard {

	private static final String INVALID_VALUE = "invalid_value";

	public static void require(boolean condition, String code, String message) {
		if (!condition) {
			throw new DomainRuleViolationException(code, message);
		}
	}

	public static <T> T notNull(T value, String label) {
		require(value != null, INVALID_VALUE, label + " é obrigatório.");
		return value;
	}

	public static String notBlank(String value, String label) {
		require(StringUtils.hasText(value), INVALID_VALUE, label + " é obrigatório.");
		return value.trim();
	}

	public static String text(String value, int maximum, String label) {
		String trimmed = notBlank(value, label);
		require(trimmed.length() <= maximum, INVALID_VALUE, label + " aceita no máximo " + maximum + " caracteres.");
		return trimmed;
	}

	public static String optionalText(String value, int maximum, String label) {
		if (!StringUtils.hasText(value)) {
			return null;
		}
		return text(value, maximum, label);
	}

	public static String matches(String value, String expression, String message) {
		require(value != null && value.matches(expression), INVALID_VALUE, message);
		return value;
	}

}
