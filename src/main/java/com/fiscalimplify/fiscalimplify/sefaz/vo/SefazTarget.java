package com.fiscalimplify.fiscalimplify.sefaz.vo;

import com.fiscalimplify.fiscalimplify.certificate.vo.A1Credential;
import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import java.util.UUID;

/**
 * Quem chama a SEFAZ e onde: empresa, UF, ambiente e credencial.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record SefazTarget(UUID companyId, BrazilianState state, FiscalEnvironment environment, A1Credential credential) {
}
