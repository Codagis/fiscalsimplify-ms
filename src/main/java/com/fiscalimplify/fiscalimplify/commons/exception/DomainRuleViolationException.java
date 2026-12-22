package com.fiscalimplify.fiscalimplify.commons.exception;

import lombok.Getter;

/**
 * Violação de uma regra de negócio. Carrega um código estável, devolvido ao cliente com o status 422.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
public class DomainRuleViolationException extends RuntimeException {

	private final String code;

	public DomainRuleViolationException(String code, String message) {
		super(message);
		this.code = code;
	}

}
