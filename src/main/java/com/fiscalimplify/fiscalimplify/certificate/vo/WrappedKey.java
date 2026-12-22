package com.fiscalimplify.fiscalimplify.certificate.vo;

/**
 * Chave de dados em claro, usada só em memória, e a versão cifrada que vai para o banco.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record WrappedKey(byte[] plain, String wrapped, String masterKeyId) {

	@Override
	public String toString() {
		return "WrappedKey[oculto]";
	}

}
