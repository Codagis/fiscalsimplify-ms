package com.fiscalimplify.fiscalimplify.support;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

/**
 * Emissor de tokens local, no papel do Keycloak.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public final class TestTokens {

	public static final TestTokens INSTANCE = new TestTokens();

	private final RSAKey key;

	private final HttpServer server;

	private TestTokens() {
		try {
			key = new RSAKeyGenerator(2048).keyID("teste").generate();
			server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
			byte[] keys = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
			server.createContext("/protocol/openid-connect/certs", exchange -> {
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, keys.length);
				exchange.getResponseBody().write(keys);
				exchange.close();
			});
			server.start();
		}
		catch (IOException | JOSEException exception) {
			throw new IllegalStateException(exception);
		}
	}

	public String issuer() {
		return "http://127.0.0.1:" + server.getAddress().getPort();
	}

	public String application(String clientId, String scope) {
		return sign(base().subject("service-" + clientId).claim("azp", clientId).claim("scope", scope));
	}

	public String person(String subject, List<String> methods, Instant loginAt) {
		return sign(base().subject(subject).claim("azp", "fiscalsimplify-admin").claim("amr", methods).claim("auth_time", loginAt.getEpochSecond()));
	}

	public String administrator(String subject, List<String> methods) {
		return sign(base().subject(subject).claim("azp", "fiscalsimplify-admin").claim("amr", methods).claim("auth_time", Instant.now().getEpochSecond())
				.claim("realm_access", java.util.Map.of("roles", List.of("fiscal-admin"))));
	}

	public JWTClaimsSet.Builder base() {
		return new JWTClaimsSet.Builder().issuer(issuer()).audience("fiscalsimplify-api").claim("typ", "Bearer")
				.issueTime(java.util.Date.from(Instant.now()))
				.expirationTime(java.util.Date.from(Instant.now().plusSeconds(300)));
	}

	public String sign(JWTClaimsSet.Builder claims) {
		return sign(claims, key);
	}

	public String sign(JWTClaimsSet.Builder claims, RSAKey signingKey) {
		try {
			SignedJWT token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("teste").build(), claims.build());
			token.sign(new RSASSASigner(signingKey));
			return token.serialize();
		}
		catch (JOSEException exception) {
			throw new IllegalStateException(exception);
		}
	}

}
