package com.fiscalimplify.fiscalimplify.certificate.service;

import com.fiscalimplify.fiscalimplify.certificate.vo.A1Credential;
import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Raízes confiáveis: as do Java mais a raiz v10 da ICP-Brasil. Usadas no TLS com a SEFAZ. No certificado enviado
 * confere o emissor e as assinaturas da cadeia que vier no arquivo; a validação completa e a revogação ficam com a
 * SEFAZ.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
public class IcpBrasilTrust {

	private static final String ROOT_RESOURCE = "sefaz/icp-brasil-v10.crt";

	private static final String BRAZILIAN_AUTHORITY = "O=ICP-Brasil";

	public TrustManager[] trustManagers() {
		try {
			KeyStore anchors = KeyStore.getInstance("PKCS12");
			anchors.load(null, null);
			int position = 0;
			for (X509Certificate authority : platformAuthorities()) {
				anchors.setCertificateEntry("java-" + position++, authority);
			}
			for (X509Certificate authority : additionalAuthorities()) {
				anchors.setCertificateEntry("icp-" + position++, authority);
			}
			TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
			factory.init(anchors);
			return factory.getTrustManagers();
		}
		catch (GeneralSecurityException | IOException exception) {
			throw new IllegalStateException("Não foi possível montar as autoridades confiáveis.", exception);
		}
	}

	public void requireTrusted(A1Credential credential) {
		String issuer = credential.chain().getLast().getIssuerX500Principal().getName();
		DomainGuard.require(issuer.contains(BRAZILIAN_AUTHORITY), "certificate_not_trusted",
				"O certificado não foi emitido por uma autoridade da ICP-Brasil.");
		IntStream.range(1, credential.chain().size())
				.forEach(position -> requireSignedBy(credential.chain().get(position - 1), credential.chain().get(position)));
	}

	private void requireSignedBy(X509Certificate certificate, X509Certificate authority) {
		try {
			certificate.verify(authority.getPublicKey());
		}
		catch (GeneralSecurityException exception) {
			throw new DomainRuleViolationException("certificate_not_trusted", "A cadeia do certificado não confere.");
		}
	}

	protected List<X509Certificate> additionalAuthorities() throws GeneralSecurityException, IOException {
		try (InputStream content = new ClassPathResource(ROOT_RESOURCE).getInputStream()) {
			return List.of((X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(content));
		}
	}

	private List<X509Certificate> platformAuthorities() throws GeneralSecurityException {
		TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
		factory.init((KeyStore) null);
		return Arrays.stream(factory.getTrustManagers())
				.filter(X509TrustManager.class::isInstance)
				.map(X509TrustManager.class::cast)
				.flatMap(manager -> Arrays.stream(manager.getAcceptedIssuers()))
				.toList();
	}

}
