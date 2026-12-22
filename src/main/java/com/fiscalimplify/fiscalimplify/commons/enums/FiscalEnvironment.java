package com.fiscalimplify.fiscalimplify.commons.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Ambiente da SEFAZ. Notas de homologação não têm valor fiscal.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum FiscalEnvironment implements DomainEnum {

	PRODUCTION("Produção", "Notas com valor fiscal.", "1"),

	HOMOLOGATION("Homologação", "Notas de teste, sem valor fiscal.", "2");

	private final String label;

	private final String description;

	private final String code;

	public boolean isHomologation() {
		return this == HOMOLOGATION;
	}

}
