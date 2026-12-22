package com.fiscalimplify.fiscalimplify.sefaz.service;

import com.fiscalimplify.fiscalimplify.certificate.service.CertificateVault;
import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import com.fiscalimplify.fiscalimplify.company.service.IssuerService;
import com.fiscalimplify.fiscalimplify.sefaz.vo.SefazTarget;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Reúne UF, ambiente ativo e certificado da empresa para uma chamada à SEFAZ.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
@RequiredArgsConstructor
public class SefazTargetFactory {

	private final IssuerService issuerService;

	private final CertificateVault certificateVault;

	public SefazTarget create(UUID companyId) {
		return create(companyId, issuerService.settingOf(companyId).getEnvironment());
	}

	public SefazTarget create(UUID companyId, FiscalEnvironment environment) {
		Issuer issuer = issuerService.requireReady(companyId);
		return new SefazTarget(companyId, issuer.getState(), environment, certificateVault.open(companyId));
	}

}
