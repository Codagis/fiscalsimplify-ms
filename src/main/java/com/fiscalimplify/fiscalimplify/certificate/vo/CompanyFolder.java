package com.fiscalimplify.fiscalimplify.certificate.vo;

import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;

/**
 * Pasta da empresa no armazenamento: o nome dela, sem acentos, seguido do CNPJ, para que empresas de mesmo nome não
 * dividam a pasta.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record CompanyFolder(String path) {

	private static final String ROOT = "empresas/";

	private static final int MAXIMUM_NAME_LENGTH = 100;

	public static CompanyFolder of(Issuer issuer) {
		String plain = Normalizer.normalize(issuer.getLegalName(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		String name = plain.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
		String limited = name.substring(0, Math.min(name.length(), MAXIMUM_NAME_LENGTH)) + " " + issuer.getCnpj();
		return new CompanyFolder(ROOT + limited.trim().replaceAll(" +", "-"));
	}

	public static boolean contains(String storageKey) {
		return storageKey.startsWith(ROOT);
	}

	public static CompanyFolder holding(String storageKey) {
		return new CompanyFolder(storageKey.substring(0, storageKey.lastIndexOf('/')));
	}

	public String certificateKey(UUID certificateId) {
		return path + "/certificado-" + certificateId + ".p12.enc";
	}

	public String dataKey() {
		return path + "/dados.json";
	}

}
