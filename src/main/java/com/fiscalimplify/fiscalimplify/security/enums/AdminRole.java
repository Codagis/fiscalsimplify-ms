package com.fiscalimplify.fiscalimplify.security.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Papel de uma pessoa na área administrativa. Vem do banco, nunca do token.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum AdminRole implements DomainEnum {

	FISCAL_ADMIN("Administração fiscal", "Cadastra empresas, certificados, aplicações e regras."),

	FISCAL_ACCOUNTANT("Contabilidade", "Mantém as regras tributárias.");

	private final String label;

	private final String description;

}
