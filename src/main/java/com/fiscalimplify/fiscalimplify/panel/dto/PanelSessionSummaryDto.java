package com.fiscalimplify.fiscalimplify.panel.dto;

import java.time.Instant;

/**
 * O que a tela mostra sobre a sessão atual.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record PanelSessionSummaryDto(String name, Instant expiresAt) {
}
