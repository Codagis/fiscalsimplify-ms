package com.fiscalimplify.fiscalimplify.commons.exception;

import lombok.Getter;

/**
 * Conflito com o estado atual do recurso. Vira 409 com um código estável.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
public class ResourceConflictException extends RuntimeException {

	private final String code;

	public ResourceConflictException(String code, String message) {
		super(message);
		this.code = code;
	}

}
