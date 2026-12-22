package com.fiscalimplify.fiscalimplify.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fiscalimplify.fiscalimplify.company.service.IssuerService;
import com.fiscalimplify.fiscalimplify.security.dto.ApiClientRequest;
import com.fiscalimplify.fiscalimplify.security.entity.AdminUser;
import com.fiscalimplify.fiscalimplify.security.enums.AdminRole;
import com.fiscalimplify.fiscalimplify.support.Samples;
import com.fiscalimplify.fiscalimplify.support.SecurityTestSupport;
import com.fiscalimplify.fiscalimplify.support.TestCertificates;
import com.fiscalimplify.fiscalimplify.support.TestCnpjs;
import com.fiscalimplify.fiscalimplify.support.TestTokens;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

/**
 * Acesso negado por padrão: token, aplicação, vínculo com a empresa, escopo, papel, segundo fator e login recente.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
class SecurityTests extends SecurityTestSupport {

	private static final AtomicInteger SEQUENCE = new AtomicInteger(1);

	@Autowired
	private IssuerService issuerService;

	@Test
	void rotasNovasExigemToken() throws Exception {
		mockMvc.perform(get("/api/v1/admin/companies")).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("unauthorized")).andExpect(header().exists("X-Request-Id"));
		mockMvc.perform(get("/api/v1/companies/" + newCompany())).andExpect(status().isUnauthorized());
	}

	@Test
	void chaveDaApiAntigaNaoAbreRotaNova() throws Exception {
		mockMvc.perform(get("/api/v1/admin/companies").header("X-API-Key", "chave-de-teste")).andExpect(status().isUnauthorized());
	}

	@Test
	void recusaTokenDeOutroEmissorAudienciaTipoAssinaturaOuVencido() throws Exception {
		UUID company = newCompany();
		String clientId = "app-" + UUID.randomUUID();
		apiClientService.link(apiClientService.register(new ApiClientRequest(clientId, "App")), company);
		TestTokens tokens = TestTokens.INSTANCE;
		expectCompany(company, tokens.application(clientId, ALL_SCOPES), 200);
		expectCompany(company, tokens.sign(claims(clientId).issuer("http://outro")), 401);
		expectCompany(company, tokens.sign(claims(clientId).audience("outra-api")), 401);
		expectCompany(company, tokens.sign(claims(clientId).claim("typ", "ID")), 401);
		expectCompany(company, tokens.sign(claims(clientId).expirationTime(java.util.Date.from(Instant.now().minusSeconds(120)))), 401);
		expectCompany(company, tokens.sign(claims(clientId), new RSAKeyGenerator(2048).keyID("teste").generate()), 401);
		expectCompany(company, tokens.application("desconhecida", ALL_SCOPES), 401);
	}

	@Test
	void aplicacaoDesativadaPerdeAcessoNaHora() throws Exception {
		UUID company = newCompany();
		String clientId = "app-" + UUID.randomUUID();
		UUID id = apiClientService.register(new ApiClientRequest(clientId, "App"));
		apiClientService.link(id, company);
		String token = TestTokens.INSTANCE.application(clientId, ALL_SCOPES);
		expectCompany(company, token, 200);
		mockMvc.perform(patch("/api/v1/admin/api-clients/" + id).header("Authorization", admin()).contentType("application/json").content("{\"active\":false}"))
				.andExpect(status().isNoContent());
		expectCompany(company, token, 401);
	}

	@Test
	void aplicacaoNaoEnxergaEmpresaDeOutra() throws Exception {
		UUID other = newCompany();
		String token = application(ALL_SCOPES, newCompany());
		mockMvc.perform(get("/api/v1/companies/" + other).header("Authorization", token)).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("not_found"));
		mockMvc.perform(get("/api/v1/companies/" + other + "/nfe").header("Authorization", token)).andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/companies/nao-e-uuid").header("Authorization", token)).andExpect(status().isNotFound());
	}

	@Test
	void aplicacaoSemEscopoNaoEmiteENaoAdministra() throws Exception {
		UUID company = newCompany();
		String token = application("nfe:read", company);
		mockMvc.perform(post("/api/v1/companies/" + company + "/nfe").header("Authorization", token).header("Idempotency-Key", "a")
				.contentType("application/json").content(objectMapper.writeValueAsString(Samples.sale()))).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("access_denied"));
		mockMvc.perform(get("/api/v1/admin/companies").header("Authorization", token)).andExpect(status().isForbidden());
	}

	@Test
	void pessoaSemSegundoFatorNaoAcessaNada() throws Exception {
		String subject = "pessoa-" + UUID.randomUUID();
		adminUserRepository.save(new AdminUser(subject, "Pessoa", AdminRole.FISCAL_ADMIN));
		String token = "Bearer " + TestTokens.INSTANCE.person(subject, List.of("pwd"), Instant.now());
		mockMvc.perform(get("/api/v1/admin/companies").header("Authorization", token)).andExpect(status().isForbidden());
	}

	@Test
	void contabilidadeCuidaDasRegrasMasNaoDasEmpresas() throws Exception {
		String token = admin(AdminRole.FISCAL_ACCOUNTANT);
		mockMvc.perform(get("/api/v1/admin/companies").header("Authorization", token)).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/admin/companies/" + newCompany() + "/tax-rules").header("Authorization", token)).andExpect(status().isOk());
	}

	@Test
	void producaoECertificadoExigemLoginRecente() throws Exception {
		UUID company = newCompany();
		String subject = "pessoa-" + UUID.randomUUID();
		adminUserRepository.save(new AdminUser(subject, "Pessoa", AdminRole.FISCAL_ADMIN));
		String old = "Bearer " + TestTokens.INSTANCE.person(subject, List.of("pwd", "otp"), Instant.now().minusSeconds(3600));
		String settings = "/api/v1/admin/companies/" + company + "/nfe-settings";
		String production = "{\"defaultSeries\":1,\"environment\":\"PRODUCTION\"}";
		mockMvc.perform(put(settings).header("Authorization", old).contentType("application/json").content(production)).andExpect(status().isForbidden());
		mockMvc.perform(put(settings).header("Authorization", old).contentType("application/json").content("{\"defaultSeries\":2,\"environment\":\"HOMOLOGATION\"}"))
				.andExpect(status().isOk());
		mockMvc.perform(put(settings).header("Authorization", admin()).contentType("application/json").content(production)).andExpect(status().isOk());
		mockMvc.perform(multipart(org.springframework.http.HttpMethod.PUT, "/api/v1/admin/companies/" + company + "/certificate")
				.file(new MockMultipartFile("file", TestCertificates.pkcs12("first"))).param("password", TestCertificates.PASSWORD)
				.header("Authorization", old)).andExpect(status().isForbidden());
	}

	@Test
	void rotasAntigasContinuamComAChaveDaApi() throws Exception {
		mockMvc.perform(get("/companies")).andExpect(status().is4xxClientError());
		mockMvc.perform(get("/companies").header("X-API-Key", "chave-de-teste")).andExpect(status().isOk());
		mockMvc.perform(get("/health")).andExpect(status().isOk());
	}

	private JWTClaimsSet.Builder claims(String clientId) {
		return TestTokens.INSTANCE.base().subject("s").claim("azp", clientId).claim("scope", ALL_SCOPES);
	}

	private void expectCompany(UUID company, String token, int expected) throws Exception {
		mockMvc.perform(get("/api/v1/companies/" + company).header("Authorization", "Bearer " + token)).andExpect(status().is(expected));
	}

	private UUID newCompany() {
		return issuerService.register(Samples.company(TestCnpjs.next(SEQUENCE.getAndIncrement()), 3));
	}

}
