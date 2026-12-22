package com.fiscalimplify.fiscalimplify.panel.dto;

import java.time.Instant;

/**
 * Link de uso único para a tela de cadastro e o instante em que ele deixa de valer.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record PanelLinkDto(String url, Instant expiresAt) {

	@Override
	public String toString() {
		return "PanelLinkDto[expiresAt=" + expiresAt + "]";
	}

}
