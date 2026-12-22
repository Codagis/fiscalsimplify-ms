package com.fiscalimplify.fiscalimplify.panel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Código do link, enviado pela página de entrada para abrir a sessão.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record PanelEntryRequest(@NotBlank @Size(max = 100) String token) {

	@Override
	public String toString() {
		return "PanelEntryRequest[]";
	}

}
