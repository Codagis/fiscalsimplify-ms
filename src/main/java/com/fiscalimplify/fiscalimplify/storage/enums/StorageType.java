package com.fiscalimplify.fiscalimplify.storage.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Onde os arquivos fiscais ficam guardados.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum StorageType implements DomainEnum {

	LOCAL("Disco local", "Somente para desenvolvimento."),

	R2("Cloudflare R2", "Armazenamento dos servidores.");

	private final String label;

	private final String description;

}
