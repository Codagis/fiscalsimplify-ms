package com.fiscalimplify.fiscalimplify.commons.exception;

import lombok.Getter;

/**
 * Falha de um serviço externo (SEFAZ ou armazenamento). Vira 502 com um código estável.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
public class ExternalServiceException extends RuntimeException {

	private final String code;

	public ExternalServiceException(String code, String message, Throwable cause) {
		super(message, cause);
		this.code = code;
	}

}
