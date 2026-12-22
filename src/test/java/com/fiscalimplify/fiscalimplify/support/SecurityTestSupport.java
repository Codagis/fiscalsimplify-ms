package com.fiscalimplify.fiscalimplify.support;

import com.fiscalimplify.fiscalimplify.certificate.service.IcpBrasilTrust;
import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.security.dto.ApiClientRequest;
import com.fiscalimplify.fiscalimplify.security.entity.AdminUser;
import com.fiscalimplify.fiscalimplify.security.enums.AdminRole;
import com.fiscalimplify.fiscalimplify.security.repository.AdminUserRepository;
import com.fiscalimplify.fiscalimplify.security.service.ApiClientService;
import com.fiscalimplify.fiscalimplify.sefaz.enums.SefazService;
import com.fiscalimplify.fiscalimplify.sefaz.service.SefazEndpoints;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

/**
 * Aplicação completa com banco embutido, emissor de tokens local e SEFAZ simulada.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
@org.springframework.context.annotation.Import(SecurityTestSupport.Simulators.class)
public abstract class SecurityTestSupport extends PostgresTestSupport {

	protected static final String ALL_SCOPES = "nfe:issue nfe:read company:read";

	private static final Path STORAGE = temporaryDirectory();

	@Autowired
	protected MockMvc mockMvc;

	@Autowired
	protected JdbcTemplate jdbcTemplate;

	@Autowired
	protected ObjectMapper objectMapper;

	@Autowired
	protected ApiClientService apiClientService;

	@Autowired
	protected AdminUserRepository adminUserRepository;

	@DynamicPropertySource
	static void registerApplication(DynamicPropertyRegistry registry) {
		registry.add("fiscalsimplify.security.issuer-uri", TestTokens.INSTANCE::issuer);
		registry.add("fiscalsimplify.certificate.master-key", () -> Base64.getEncoder().encodeToString(new byte[32]));
		registry.add("fiscalsimplify.storage.type", () -> "LOCAL");
		registry.add("fiscalsimplify.storage.local-directory", STORAGE::toString);
		registry.add("fiscalsimplify.technical-responsible.cnpj", () -> "");
		registry.add("fiscalimplify.api.key", () -> "chave-de-teste");
		registry.add("fiscalimplify.webhook.secret", () -> "segredo-de-teste");
		registry.add("fiscalimplify.security.disable", () -> "false");
		registry.add("nuvemfiscal.client-id", () -> "teste");
		registry.add("nuvemfiscal.client-secret", () -> "teste");
		registry.add("nuvemfiscal.base-url", () -> "http://127.0.0.1:1");
		registry.add("nuvemfiscal.auth-url", () -> "http://127.0.0.1:1");
	}

	protected String admin() {
		return admin(AdminRole.FISCAL_ADMIN);
	}

	protected String admin(AdminRole role) {
		String subject = "pessoa-" + UUID.randomUUID();
		adminUserRepository.save(new AdminUser(subject, "Pessoa de Teste", role));
		return "Bearer " + TestTokens.INSTANCE.person(subject, List.of("pwd", "otp"), Instant.now());
	}

	protected String application(String scope, UUID... companies) {
		String clientId = "app-" + UUID.randomUUID();
		UUID id = apiClientService.register(new ApiClientRequest(clientId, "Aplicação de Teste"));
		Arrays.stream(companies).forEach(company -> apiClientService.link(id, company));
		return "Bearer " + TestTokens.INSTANCE.application(clientId, scope);
	}

	private static Path temporaryDirectory() {
		try {
			return Files.createTempDirectory("fiscal-storage");
		}
		catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	@TestConfiguration
	static class Simulators {

		@Bean
		@Primary
		IcpBrasilTrust testTrust() {
			return new TestTrust();
		}

		@Bean
		@Primary
		SefazEndpoints testEndpoints() throws IOException {
			return new SefazEndpoints() {
				@Override
				public URI find(BrazilianState state, FiscalEnvironment environment, SefazService service) {
					super.find(state, environment, service);
					return SefazStub.INSTANCE.address(service);
				}
			};
		}

	}

}
