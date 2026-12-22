package com.fiscalimplify.fiscalimplify.commons.exception;

/**
 * Recurso inexistente ou não visível para quem pediu. Vira 404, sem revelar qual dos dois casos ocorreu.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public class ResourceNotFoundException extends RuntimeException {

	public ResourceNotFoundException(String message) {
		super(message);
	}

}
