package com.fiscalimplify.fiscalimplify.security.vo;

import java.util.UUID;

/**
 * Identidade autenticada: aplicação consumidora ou pessoa da administração.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record FiscalPrincipal(UUID id, String name, boolean person) {
}
