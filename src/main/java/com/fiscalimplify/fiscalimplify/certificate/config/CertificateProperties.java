package com.fiscalimplify.fiscalimplify.certificate.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Chave mestra que protege os certificados. A anterior só é usada para ler o que foi cifrado antes de uma troca.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Validated
@ConfigurationProperties("fiscalsimplify.certificate")
public record CertificateProperties(@NotBlank String masterKey, String previousMasterKey) {

	@Override
	public String toString() {
		return "CertificateProperties[oculto]";
	}

}
