package com.fiscalimplify.fiscalimplify.taxrule.vo;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * DIFAL para consumidor final não contribuinte de outra UF. O tipo de base depende da lei do estado de destino e
 * precisa ser informado.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record DestinationDefinition(@NotNull BigDecimal internalRate, @NotNull BigDecimal interstateRate,
		BigDecimal povertyFundRate, @NotNull Boolean taxIncludedInBase) {
}
