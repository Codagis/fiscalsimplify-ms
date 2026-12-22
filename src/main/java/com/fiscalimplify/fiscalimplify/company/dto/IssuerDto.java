package com.fiscalimplify.fiscalimplify.company.dto;

import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.company.enums.TaxRegime;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Dados da empresa e o que ainda falta para ela emitir.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record IssuerDto(UUID id, String cnpj, String legalName, String tradeName, String stateRegistration, String state,
		String cityName, TaxRegime taxRegime, int defaultSeries, FiscalEnvironment environment,
		Instant certificateExpiresAt, boolean readyToIssue, List<String> pendingItems) {
}
