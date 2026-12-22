package com.fiscalimplify.fiscalimplify.homologation.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Liga o emissor de teste pela linha de comando.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@ConfigurationProperties("fiscalsimplify.homologation-runner")
public record HomologationRunnerProperties(boolean enabled, String file, String certificatePassword) {

	@Override
	public String toString() {
		return "HomologationRunnerProperties[enabled=" + enabled + "]";
	}

}
