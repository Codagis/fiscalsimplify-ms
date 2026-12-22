package com.fiscalimplify.fiscalimplify.company.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.DomainEnum;
import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import java.util.Arrays;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Código de Regime Tributário (CRT) do emitente. Define se o ICMS usa CST ou CSOSN e se há IBS/CBS.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum TaxRegime implements DomainEnum {

	SIMPLES_NACIONAL("Simples Nacional", "Usa CSOSN.", 1, true),

	SIMPLES_EXCESS("Simples Nacional, excesso de sublimite", "Recolhe ICMS pelo regime normal e usa CST.", 2, false),

	NORMAL("Regime normal", "Usa CST e informa IBS e CBS.", 3, false),

	MEI("Microempreendedor individual", "Usa CSOSN e não informa IBS nem CBS.", 4, true);

	private final String label;

	private final String description;

	private final int code;

	private final boolean simplesCodes;

	public static TaxRegime of(int code) {
		return Arrays.stream(values())
				.filter(regime -> regime.code == code)
				.findFirst()
				.orElseThrow(() -> new DomainRuleViolationException("invalid_tax_regime", "CRT inválido: " + code + "."));
	}

}
