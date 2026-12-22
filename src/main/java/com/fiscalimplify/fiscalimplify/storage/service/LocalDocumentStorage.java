package com.fiscalimplify.fiscalimplify.storage.service;

import com.fiscalimplify.fiscalimplify.commons.exception.ExternalServiceException;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Armazenamento em disco para desenvolvimento.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public class LocalDocumentStorage implements DocumentStorage {

	private final Path root;

	public LocalDocumentStorage(Path root) {
		this.root = root.toAbsolutePath().normalize();
	}

	@Override
	public void put(String key, byte[] content, String contentType) {
		try {
			Path target = resolve(key);
			Files.createDirectories(target.getParent());
			Files.write(target, content);
		}
		catch (IOException exception) {
			throw new ExternalServiceException("storage_unavailable", "Não foi possível guardar o arquivo.", exception);
		}
	}

	@Override
	public byte[] get(String key) {
		try {
			return Files.readAllBytes(resolve(key));
		}
		catch (IOException exception) {
			throw new ExternalServiceException("storage_unavailable", "Não foi possível ler o arquivo.", exception);
		}
	}

	private Path resolve(String key) {
		Path target = root.resolve(key).normalize();
		DomainGuard.require(target.startsWith(root), "invalid_storage_key", "Chave de arquivo inválida.");
		return target;
	}

}
