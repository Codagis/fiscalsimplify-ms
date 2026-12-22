package com.fiscalimplify.fiscalimplify.storage.service;

/**
 * Guarda e devolve arquivos fiscais por chave. Nunca é chamado dentro de uma transação de banco.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface DocumentStorage {

	void put(String key, byte[] content, String contentType);

	byte[] get(String key);

}
