package com.fiscalimplify.fiscalimplify.panel.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Administrador reconhecido na tela e o fim da sessão dele.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record PanelSessionDto(UUID adminUserId, String subject, String name, Instant expiresAt) {
}
