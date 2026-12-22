package com.fiscalimplify.fiscalimplify.sefaz.config;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Tempos limite das chamadas à SEFAZ.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Validated
@ConfigurationProperties("fiscalsimplify.sefaz")
public record SefazProperties(@NotNull Duration connectTimeout, @NotNull Duration readTimeout) {
}
