package com.fiscalimplify.fiscalimplify.sefaz.dto;

import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;

/**
 * Situação do autorizador da empresa.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record SefazStatusDto(boolean operating, String statusCode, String message, FiscalEnvironment environment) {
}
