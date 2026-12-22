package com.fiscalimplify.fiscalimplify.certificate.service;

import com.fiscalimplify.fiscalimplify.certificate.config.CertificateProperties;
import com.fiscalimplify.fiscalimplify.certificate.vo.WrappedKey;
import com.fiscalimplify.fiscalimplify.commons.crypto.Digests;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Cifra em envelope com AES-256-GCM: cada certificado tem uma chave de dados própria, cifrada pela chave mestra. O
 * contexto (id do certificado) é autenticado junto, para impedir troca de arquivos entre empresas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
public class EnvelopeCipher {

	private static final int KEY_BYTES = 32;

	private static final int NONCE_BYTES = 12;

	private static final int TAG_BITS = 128;

	private static final SecureRandom RANDOM = new SecureRandom();

	private final String currentKeyId;

	private final Map<String, byte[]> masterKeys;

	public EnvelopeCipher(CertificateProperties properties) {
		byte[] current = decodeMasterKey(properties.masterKey());
		this.currentKeyId = keyId(current);
		Map<String, byte[]> keys = new LinkedHashMap<>();
		keys.put(currentKeyId, current);
		if (StringUtils.hasText(properties.previousMasterKey())) {
			byte[] previous = decodeMasterKey(properties.previousMasterKey());
			keys.put(keyId(previous), previous);
		}
		this.masterKeys = Map.copyOf(keys);
	}

	public WrappedKey newDataKey(String context) {
		byte[] dataKey = randomBytes(KEY_BYTES);
		return new WrappedKey(dataKey, encode(seal(masterKeys.get(currentKeyId), dataKey, context)), currentKeyId);
	}

	public byte[] unwrap(String wrappedKey, String masterKeyId, String context) {
		byte[] masterKey = Optional.ofNullable(masterKeys.get(masterKeyId))
				.orElseThrow(() -> new IllegalStateException("A chave mestra que cifrou este certificado não está configurada."));
		return open(masterKey, Base64.getDecoder().decode(wrappedKey), context);
	}

	public byte[] seal(byte[] key, byte[] content, String context) {
		byte[] nonce = randomBytes(NONCE_BYTES);
		byte[] encrypted = run(Cipher.ENCRYPT_MODE, key, nonce, content, context);
		return ByteBuffer.allocate(nonce.length + encrypted.length).put(nonce).put(encrypted).array();
	}

	public byte[] open(byte[] key, byte[] sealed, String context) {
		byte[] nonce = Arrays.copyOf(sealed, NONCE_BYTES);
		return run(Cipher.DECRYPT_MODE, key, nonce, Arrays.copyOfRange(sealed, NONCE_BYTES, sealed.length), context);
	}

	private static byte[] run(int mode, byte[] key, byte[] nonce, byte[] input, String context) {
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_BITS, nonce));
			cipher.updateAAD(context.getBytes(StandardCharsets.UTF_8));
			return cipher.doFinal(input);
		}
		catch (GeneralSecurityException exception) {
			throw new IllegalStateException("Falha ao cifrar ou decifrar o certificado.", exception);
		}
	}

	private static byte[] decodeMasterKey(String encoded) {
		byte[] key = Base64.getDecoder().decode(encoded.trim());
		if (key.length != KEY_BYTES) {
			throw new IllegalArgumentException("A chave mestra deve ter 32 bytes em Base64 (openssl rand -base64 32).");
		}
		return key;
	}

	private static String keyId(byte[] key) {
		return Digests.sha256Hex(key).substring(0, 16);
	}

	private static String encode(byte[] content) {
		return Base64.getEncoder().encodeToString(content);
	}

	private static byte[] randomBytes(int length) {
		byte[] bytes = new byte[length];
		RANDOM.nextBytes(bytes);
		return bytes;
	}

}
