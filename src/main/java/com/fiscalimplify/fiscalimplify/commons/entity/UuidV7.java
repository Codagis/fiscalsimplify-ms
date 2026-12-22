package com.fiscalimplify.fiscalimplify.commons.entity;

import java.security.SecureRandom;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Gerador de UUID versão 7: os primeiros 48 bits são o instante, o que mantém os índices ordenados por criação.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class UuidV7 {

	private static final SecureRandom RANDOM = new SecureRandom();

	public static UUID next() {
		long mostSignificant = System.currentTimeMillis() << 16 | 0x7000L | RANDOM.nextInt(0x1000);
		long leastSignificant = RANDOM.nextLong() & 0x3FFFFFFFFFFFFFFFL | 0x8000000000000000L;
		return new UUID(mostSignificant, leastSignificant);
	}

}
