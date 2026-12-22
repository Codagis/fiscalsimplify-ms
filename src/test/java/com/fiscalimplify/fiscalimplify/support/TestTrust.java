package com.fiscalimplify.fiscalimplify.support;

import com.fiscalimplify.fiscalimplify.certificate.service.IcpBrasilTrust;
import java.security.cert.X509Certificate;
import java.util.List;

/**
 * Autoridades confiáveis dos testes: as do Java mais a autoridade gerada no teste.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public class TestTrust extends IcpBrasilTrust {

	@Override
	protected List<X509Certificate> additionalAuthorities() {
		return List.of(TestCertificates.authority());
	}

}
