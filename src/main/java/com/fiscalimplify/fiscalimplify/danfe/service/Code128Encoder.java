package com.fiscalimplify.fiscalimplify.danfe.service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Código de barras da chave de acesso no padrão híbrido CODE-128C e CODE-128A da NT Conjunta 2025.001, que também
 * aceita CNPJ com letras.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Code128Encoder {

	private static final int START_C = 105;

	private static final int CODE_A = 101;

	private static final int CODE_C = 99;

	private static final int STOP = 106;

	private static final int CHECK_MODULUS = 103;

	private static final int LONG_DIGIT_RUN = 4;

	private static final String[] WIDTHS = ("212222 222122 222221 121223 121322 131222 122213 122312 132212 221213 221312 231212 112232 122132 122231 113222 "
			+ "123122 123221 223211 221132 221231 213212 223112 312131 311222 321122 321221 312212 322112 322211 212123 212321 "
			+ "232121 111323 131123 131321 112313 132113 132311 211313 231113 231311 112133 112331 132131 113123 113321 133121 "
			+ "313121 211331 231131 213113 213311 213131 311123 311321 331121 312113 312311 332111 314111 221411 431111 111224 "
			+ "111422 121124 121421 141122 141221 112214 112412 122114 122411 142112 142211 241211 221114 413111 241112 134111 "
			+ "111242 121142 121241 114212 124112 124211 411212 421112 421211 212141 214121 412121 111143 111341 131141 114113 "
			+ "114311 411113 411311 113141 114131 311141 411131 211412 211214 211232 2331112").split(" ");

	public static List<Integer> encode(String content) {
		List<Integer> codes = new ArrayList<>(List.of(START_C));
		boolean numeric = true;
		int position = 0;
		while (position < content.length()) {
			int digits = digitRun(content, position);
			if (numeric && digits >= 2) {
				codes.add(Integer.parseInt(content.substring(position, position + 2)));
				position += 2;
				continue;
			}
			boolean next = isWorthNumeric(content, position, digits);
			if (numeric != next) {
				codes.add(switchCode(next));
				numeric = next;
				continue;
			}
			codes.add(content.charAt(position) - ' ');
			position++;
		}
		codes.add(checkCode(codes));
		codes.add(STOP);
		return List.copyOf(codes);
	}

	public static List<Integer> widths(String content) {
		return encode(content).stream().flatMap(code -> WIDTHS[code].chars().mapToObj(width -> width - '0')).toList();
	}

	private static boolean isWorthNumeric(String content, int position, int digits) {
		boolean endsContent = position + digits == content.length();
		return digits % 2 == 0 && (digits >= LONG_DIGIT_RUN || digits > 0 && endsContent);
	}

	private static int switchCode(boolean numeric) {
		if (numeric) {
			return CODE_C;
		}
		return CODE_A;
	}

	private static int digitRun(String content, int start) {
		return (int) content.substring(start).chars().takeWhile(Character::isDigit).count();
	}

	private static int checkCode(List<Integer> codes) {
		return IntStream.range(0, codes.size()).map(position -> codes.get(position) * Math.max(position, 1)).sum() % CHECK_MODULUS;
	}

}
