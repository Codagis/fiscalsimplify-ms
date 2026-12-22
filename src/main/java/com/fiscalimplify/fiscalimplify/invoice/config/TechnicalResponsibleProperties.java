package com.fiscalimplify.fiscalimplify.invoice.config;

import com.fiscalimplify.fiscalimplify.commons.crypto.Digests;
import com.fiscalimplify.fiscalimplify.commons.vo.AccessKey;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/**
 * Responsável técnico pelo sistema emissor (infRespTec). Sem CNPJ, o grupo não é enviado.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@ConfigurationProperties("fiscalsimplify.technical-responsible")
public record TechnicalResponsibleProperties(String cnpj, String contact, String email, String phone, String csrtId, String csrt) {

	public boolean isConfigured() {
		return StringUtils.hasText(cnpj);
	}

	public boolean hasCsrt() {
		return StringUtils.hasText(csrt) && StringUtils.hasText(csrtId);
	}

	public String csrtHash(AccessKey accessKey) {
		return Digests.sha1Base64(csrt + accessKey.value());
	}

	@Override
	public String toString() {
		return "TechnicalResponsibleProperties[configured=" + isConfigured() + "]";
	}

}
