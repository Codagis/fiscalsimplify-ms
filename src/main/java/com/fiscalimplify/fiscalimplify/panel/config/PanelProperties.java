package com.fiscalimplify.fiscalimplify.panel.config;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Endereço público da aplicação e validade do link e da sessão da tela de cadastro. Fora do próprio computador,
 * exige HTTPS.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Validated
@ConfigurationProperties("fiscalsimplify.panel")
public record PanelProperties(@NotNull URI publicUrl, @NotNull Duration linkValidity, @NotNull Duration sessionDuration) {

	public static final String PATH = "/painel";

	private static final Set<String> LOCAL_HOSTS = Set.of("localhost", "127.0.0.1");

	public PanelProperties {
		if (publicUrl == null || publicUrl.getHost() == null || !isSafe(publicUrl)) {
			throw new IllegalArgumentException("FISCALSIMPLIFY_PUBLIC_URL deve ser o endereço completo da aplicação, com https fora do próprio computador.");
		}
		publicUrl = URI.create(publicUrl.toString().replaceAll("/+$", ""));
	}

	public String origin() {
		return publicUrl.getScheme() + "://" + publicUrl.getRawAuthority();
	}

	public String page(String name) {
		return publicUrl + PATH + "/" + name;
	}

	public String cookiePath() {
		return publicUrl.getRawPath() + PATH;
	}

	public boolean isSecure() {
		return "https".equals(publicUrl.getScheme());
	}

	private static boolean isSafe(URI address) {
		return "https".equals(address.getScheme()) || "http".equals(address.getScheme()) && LOCAL_HOSTS.contains(address.getHost());
	}

}
