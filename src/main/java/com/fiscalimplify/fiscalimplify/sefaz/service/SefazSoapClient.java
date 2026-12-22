package com.fiscalimplify.fiscalimplify.sefaz.service;

import com.fiscalimplify.fiscalimplify.certificate.service.IcpBrasilTrust;
import com.fiscalimplify.fiscalimplify.certificate.vo.A1Credential;
import com.fiscalimplify.fiscalimplify.commons.entity.UuidV7;
import com.fiscalimplify.fiscalimplify.commons.exception.ExternalServiceException;
import com.fiscalimplify.fiscalimplify.sefaz.config.SefazProperties;
import com.fiscalimplify.fiscalimplify.sefaz.enums.SefazService;
import com.fiscalimplify.fiscalimplify.sefaz.xml.XmlSupport;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.cert.Certificate;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;

/**
 * Envia mensagens SOAP 1.2 com TLS mútuo. Cada chamada cria o próprio contexto TLS com o certificado da empresa,
 * para que nunca haja mistura entre empresas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
@RequiredArgsConstructor
public class SefazSoapClient {

	private static final String ENVELOPE = """
			<?xml version="1.0" encoding="UTF-8"?><soap12:Envelope xmlns:soap12="http://www.w3.org/2003/05/soap-envelope">\
			<soap12:Body><nfeDadosMsg xmlns="%s">%s</nfeDadosMsg></soap12:Body></soap12:Envelope>""";

	private final SefazProperties properties;

	private final IcpBrasilTrust trust;

	public Document send(URI endpoint, SefazService service, String message, A1Credential credential) {
		HttpRequest request = HttpRequest.newBuilder(endpoint)
				.timeout(properties.readTimeout())
				.header(HttpHeaders.CONTENT_TYPE, "application/soap+xml; charset=utf-8; action=\"" + service.action() + "\"")
				.POST(HttpRequest.BodyPublishers.ofString(ENVELOPE.formatted(service.namespace(), message)))
				.build();
		try (HttpClient client = newClient(credential)) {
			HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
			if (response.statusCode() != HttpStatus.OK.value()) {
				throw new IOException("HTTP " + response.statusCode());
			}
			return XmlSupport.parse(response.body());
		}
		catch (IOException | IllegalArgumentException exception) {
			throw unavailable(exception);
		}
		catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw unavailable(exception);
		}
	}

	private HttpClient newClient(A1Credential credential) {
		SSLParameters parameters = new SSLParameters();
		parameters.setProtocols(new String[] {"TLSv1.3", "TLSv1.2"});
		return HttpClient.newBuilder()
				.version(HttpClient.Version.HTTP_1_1)
				.connectTimeout(properties.connectTimeout())
				.followRedirects(HttpClient.Redirect.NEVER)
				.sslContext(sslContext(credential))
				.sslParameters(parameters)
				.build();
	}

	private SSLContext sslContext(A1Credential credential) {
		try {
			char[] password = UuidV7.next().toString().toCharArray();
			KeyStore identity = KeyStore.getInstance("PKCS12");
			identity.load(null, null);
			identity.setKeyEntry("a1", credential.privateKey(), password, credential.chain().toArray(Certificate[]::new));
			KeyManagerFactory keyManagers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
			keyManagers.init(identity, password);
			SSLContext context = SSLContext.getInstance("TLS");
			context.init(keyManagers.getKeyManagers(), trust.trustManagers(), new SecureRandom());
			return context;
		}
		catch (GeneralSecurityException | IOException exception) {
			throw new IllegalStateException("Não foi possível preparar o TLS da empresa.", exception);
		}
	}

	private ExternalServiceException unavailable(Exception cause) {
		return new ExternalServiceException("sefaz_unavailable", "A SEFAZ não respondeu. Tente novamente em instantes.", cause);
	}

}
