package com.fiscalimplify.fiscalimplify.support;

import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import com.fiscalimplify.fiscalimplify.commons.vo.Cnpj;
import java.util.stream.IntStream;

/**
 * Gera CNPJs fictícios com dígitos válidos.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public final class TestCnpjs {

	private TestCnpjs() {
	}

	public static String next(int position) {
		String base = String.format("77%06d0001", position);
		return IntStream.range(0, 100).mapToObj(digits -> base + String.format("%02d", digits)).filter(TestCnpjs::isValid).findFirst().orElseThrow();
	}

	private static boolean isValid(String candidate) {
		try {
			Cnpj.of(candidate);
			return true;
		}
		catch (DomainRuleViolationException exception) {
			return false;
		}
	}

}
