package com.fiscalimplify.fiscalimplify.commons.enums;

/**
 * Contrato dos enums de domínio: cada constante tem rótulo e descrição em português, e o nome é o código gravado
 * no banco.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface DomainEnum {

	String name();

	String getLabel();

	String getDescription();

}
