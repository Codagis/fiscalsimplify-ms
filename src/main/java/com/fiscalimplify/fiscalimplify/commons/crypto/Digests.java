package com.fiscalimplify.fiscalimplify.commons.crypto;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Resumos criptográficos em texto usados para conferir a integridade de arquivos e requisições.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Digests {

	public static String sha256Hex(byte[] content) {
		return HexFormat.of().formatHex(digest("SHA-256", content));
	}

	public static String sha1Base64(String content) {
		return Base64.getEncoder().encodeToString(digest("SHA-1", content.getBytes(StandardCharsets.UTF_8)));
	}

	private static byte[] digest(String algorithm, byte[] content) {
		try {
			return MessageDigest.getInstance(algorithm).digest(content);
		}
		catch (GeneralSecurityException exception) {
			throw new IllegalStateException("Algoritmo indisponível: " + algorithm, exception);
		}
	}

}
