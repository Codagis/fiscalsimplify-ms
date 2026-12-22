package com.fiscalimplify.fiscalimplify.security.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuração do emissor de tokens (Keycloak). Sem ela a aplicação não sobe, para que nenhuma rota fique aberta
 * por engano.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Validated
@ConfigurationProperties("fiscalsimplify.security")
public record FiscalSecurityProperties(
		@NotBlank String issuerUri,
		@NotBlank String audience,
		@NotEmpty Set<String> adminClientIds,
		@NotBlank String adminRole,
		@NotNull Duration stepUpWindow) {

	public String jwkSetUri() {
		return issuerUri + "/protocol/openid-connect/certs";
	}

}
