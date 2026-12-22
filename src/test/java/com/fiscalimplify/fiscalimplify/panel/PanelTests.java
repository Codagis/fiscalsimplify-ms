package com.fiscalimplify.fiscalimplify.panel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fiscalimplify.fiscalimplify.panel.config.PanelProperties;
import com.fiscalimplify.fiscalimplify.security.entity.AdminUser;
import com.fiscalimplify.fiscalimplify.security.enums.AdminRole;
import com.fiscalimplify.fiscalimplify.support.Samples;
import com.fiscalimplify.fiscalimplify.storage.service.DocumentStorage;
import com.fiscalimplify.fiscalimplify.support.SecurityTestSupport;
import com.fiscalimplify.fiscalimplify.support.TestCertificates;
import com.fiscalimplify.fiscalimplify.support.TestCnpjs;
import com.fiscalimplify.fiscalimplify.support.TestTokens;
import com.fiscalimplify.fiscalimplify.taxrule.dto.TaxRuleRequest;
import com.fiscalimplify.fiscalimplify.taxrule.enums.OperationScope;
import com.fiscalimplify.fiscalimplify.taxrule.enums.RecipientType;
import jakarta.servlet.http.Cookie;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/**
 * Link de uso único, sessão curta e bloqueio de quem não é administrador na tela de cadastro.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@TestPropertySource(properties = "fiscalsimplify.panel.public-url=https://fiscal.exemplo.com.br/simplify")
class PanelTests extends SecurityTestSupport {

	private static final String LINKS = "/api/v1/admin/panel-links";

	private static final String COMPANIES = "/painel/api/companies";

	private static final String SESSION = "/painel/api/session";

	private static final String BODY = """
			{"cnpj":"%s","legalName":"%s","tradeName":null,"stateRegistration":"060000015","taxRegimeCode":3,"ibsCbsRegimeCode":null,"icmsBaseIncludesIbsCbs":null,
			"address":{"street":"Avenida Beira Mar","number":"100","complement":null,"district":"Meireles","cityCode":"2304400","cityName":"Fortaleza","state":"CE",
			"zipCode":"60165-121","phone":"(85) 3333-4444"}}""";

	private final String subject = "pessoa-" + UUID.randomUUID();

	@Autowired
	private DocumentStorage storage;

	@Test
	void administradorAbreATelaECadastraComOProprioNomeNaAuditoria() throws Exception {
		Cookie session = enter(newLink());
		mockMvc.perform(get("/painel/index.html").cookie(session)).andExpect(status().isOk());
		mockMvc.perform(get(SESSION).cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Pessoa de Teste"))
				.andExpect(jsonPath("$.subject").doesNotExist());
		String cnpj = TestCnpjs.next(9001);
		String location = mockMvc.perform(own(post(COMPANIES)).cookie(session).content(BODY.formatted(cnpj, "Empresa Nova"))).andExpect(status().isCreated())
				.andReturn().getResponse().getHeader("Location");
		String item = "/painel/api/" + location;
		mockMvc.perform(own(put(item)).cookie(session).content(BODY.formatted(cnpj, "Empresa Corrigida"))).andExpect(status().isOk());
		mockMvc.perform(get(item).cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$.legalName").value("Empresa Corrigida"));
		mockMvc.perform(own(post(COMPANIES)).cookie(session).content(BODY.formatted(cnpj, "Repetida"))).andExpect(status().isConflict());
		mockMvc.perform(own(post(COMPANIES)).cookie(session).content(BODY.formatted(TestCnpjs.next(9002), ""))).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("legalName"));
		assertThat(jdbcTemplate.queryForList("SELECT DISTINCT actor FROM audit_change_log WHERE table_name = 'company' AND after_data ->> 'id' = ?", String.class,
				location.substring(location.indexOf('/') + 1))).containsExactly(subject);
	}

	@Test
	void soAdministradorComPerfilNoKeycloakGeraLink() throws Exception {
		mockMvc.perform(post(LINKS)).andExpect(status().isUnauthorized());
		mockMvc.perform(post(LINKS).header("Authorization", admin())).andExpect(status().isForbidden());
		mockMvc.perform(post(LINKS).header("Authorization", application(ALL_SCOPES))).andExpect(status().isForbidden());
		mockMvc.perform(post(LINKS).header("Authorization", person(AdminRole.FISCAL_ACCOUNTANT, List.of("pwd", "otp")))).andExpect(status().isForbidden());
		String noRegistration = "Bearer " + TestTokens.INSTANCE.administrator("desconhecido", List.of("pwd", "otp"));
		mockMvc.perform(post(LINKS).header("Authorization", noRegistration)).andExpect(status().isUnauthorized());
	}

	@Test
	void semSegundoFatorNaoGeraLink() throws Exception {
		mockMvc.perform(post(LINKS).header("Authorization", person(AdminRole.FISCAL_ADMIN, List.of("pwd")))).andExpect(status().isForbidden());
	}

	@Test
	void loginAntigoNaoGeraLink() throws Exception {
		person(AdminRole.FISCAL_ADMIN, List.of("pwd", "otp"));
		String old = TestTokens.INSTANCE.sign(TestTokens.INSTANCE.base().subject(subject).claim("azp", "fiscalsimplify-admin").claim("amr", List.of("pwd", "otp"))
				.claim("auth_time", Instant.now().minusSeconds(3600).getEpochSecond()).claim("realm_access", Map.of("roles", List.of("fiscal-admin"))));
		mockMvc.perform(post(LINKS).header("Authorization", "Bearer " + old)).andExpect(status().isForbidden());
	}

	@Test
	void empresaFicaProntaParaEmitirSoPelaTela() throws Exception {
		Cookie session = enter(newLink());
		String company = "/painel/api/" + mockMvc.perform(own(post(COMPANIES)).cookie(session).content(BODY.formatted(TestCertificates.FIRST_CNPJ, "Empresa Um")))
				.andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
		mockMvc.perform(get(company + "/status").cookie(session)).andExpect(jsonPath("$.readyToIssue").value(false));
		mockMvc.perform(get(company + "/certificate").cookie(session)).andExpect(status().isNotFound());
		mockMvc.perform(certificate(company, "first", "errada").cookie(session)).andExpect(status().isUnprocessableContent());
		mockMvc.perform(certificate(company, "first", TestCertificates.PASSWORD).cookie(session)).andExpect(status().isOk())
				.andExpect(jsonPath("$.document").value(TestCertificates.FIRST_CNPJ));
		mockMvc.perform(get(company + "/status").cookie(session)).andExpect(jsonPath("$.readyToIssue").value(true));
		String numbering = company + "/next-number?series=3&environment=HOMOLOGATION";
		mockMvc.perform(get(numbering).cookie(session)).andExpect(jsonPath("$.nextNumber").value(1));
		mockMvc.perform(own(put(company + "/nfe-settings")).cookie(session).content("{\"defaultSeries\":3,\"environment\":\"HOMOLOGATION\",\"nextNumber\":41}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.defaultSeries").value(3));
		mockMvc.perform(get(numbering).cookie(session)).andExpect(jsonPath("$.nextNumber").value(41));
		TaxRuleRequest rule = new TaxRuleRequest(null, "61091000", OperationScope.INTRASTATE, RecipientType.TAXPAYER, null, LocalDate.of(2026, 1, 1), null,
				Samples.internal());
		String saved = mockMvc.perform(own(post(company + "/tax-rules")).cookie(session).content(objectMapper.writeValueAsString(rule))).andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		mockMvc.perform(own(post(company + "/tax-rules/" + objectMapper.readTree(saved).get("id").asString() + "/closing")).cookie(session)
				.content("{\"lastDay\":\"2026-12-31\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.validTo").value("2026-12-31"));
		String application = "app-" + UUID.randomUUID();
		mockMvc.perform(own(post(company + "/api-clients")).cookie(session).content("{\"clientId\":\"" + application + "\",\"name\":\"Loja\"}"))
				.andExpect(status().isCreated());
		String mine = "$[?(@.clientId=='" + application + "')]";
		String applications = mockMvc.perform(get(company + "/api-clients").cookie(session)).andExpect(jsonPath(mine + ".linked").value(true)).andReturn()
				.getResponse().getContentAsString();
		String id = com.jayway.jsonpath.JsonPath.<List<String>>read(applications, mine + ".id").getFirst();
		mockMvc.perform(own(delete(company + "/api-clients/" + id)).cookie(session)).andExpect(status().isNoContent());
		mockMvc.perform(get(company + "/api-clients").cookie(session)).andExpect(jsonPath(mine + ".linked").value(false));
		for (String path : List.of("/status", "/certificate", "/tax-rules", "/api-clients")) {
			mockMvc.perform(get(company + path)).andExpect(status().isUnauthorized());
		}
	}

	@Test
	void certificadoEDadosFicamNaPastaComONomeDaEmpresa() throws Exception {
		Cookie session = enter(newLink());
		String cnpj = TestCertificates.SECOND_CNPJ;
		String item = "/painel/api/" + mockMvc.perform(own(post(COMPANIES)).cookie(session).content(BODY.formatted(cnpj, "Padaria São João & Cia. Ltda")))
				.andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
		mockMvc.perform(certificate(item, "second", TestCertificates.PASSWORD).cookie(session)).andExpect(status().isOk());
		String folder = "empresas/padaria-sao-joao-cia-ltda-" + cnpj;
		String first = activeKey(item);
		assertThat(first).startsWith(folder + "/certificado-").endsWith(".p12.enc");
		assertThat(storage.get(first)).isNotEmpty();
		String data = new String(storage.get(folder + "/dados.json"), java.nio.charset.StandardCharsets.UTF_8);
		assertThat(data).contains("Padaria São João & Cia. Ltda", cnpj, first, "encryptedPassword").doesNotContain("\"" + TestCertificates.PASSWORD + "\"");
		mockMvc.perform(own(put(item)).cookie(session).content(BODY.formatted(cnpj, "Novo Nome Ltda"))).andExpect(status().isOk());
		mockMvc.perform(certificate(item, "second", TestCertificates.PASSWORD).cookie(session)).andExpect(status().isOk());
		String second = activeKey(item);
		assertThat(second).startsWith(folder + "/certificado-").isNotEqualTo(first);
		assertThat(new String(storage.get(folder + "/dados.json"), java.nio.charset.StandardCharsets.UTF_8)).contains("Novo Nome Ltda", second);
	}

	private String activeKey(String item) {
		return jdbcTemplate.queryForObject("SELECT storage_key FROM company_certificate WHERE status = 'ACTIVE' AND company_id = CAST(? AS uuid)", String.class,
				item.substring(item.lastIndexOf('/') + 1));
	}

	@Test
	void linkValeUmaVezEONovoCancelaOAnterior() throws Exception {
		String token = person(AdminRole.FISCAL_ADMIN, List.of("pwd", "otp"));
		String first = link(token);
		String second = link(token);
		refuse(first);
		enter(second);
		refuse(second);
		refuse("inventado");
	}

	@Test
	void linkUsadoAoMesmoTempoAbreUmaSoSessao() throws Exception {
		String link = newLink();
		try (var executor = java.util.concurrent.Executors.newFixedThreadPool(8)) {
			List<java.util.concurrent.Callable<Integer>> attempts = java.util.Collections.nCopies(8,
					() -> mockMvc.perform(own(post(SESSION)).content("{\"token\":\"" + link + "\"}")).andReturn().getResponse().getStatus());
			List<Integer> results = new ArrayList<>();
			for (var result : executor.invokeAll(attempts)) {
				results.add(result.get());
			}
			assertThat(results).containsOnlyOnce(204).contains(422);
		}
	}

	@Test
	void linkESessaoVencidosNaoAbremATela() throws Exception {
		String expired = newLink();
		jdbcTemplate.update("UPDATE panel_access SET link_expires_at = now() - interval '1 second'");
		refuse(expired);
		jdbcTemplate.update("DELETE FROM panel_access");
		Cookie session = enter(link(token(subject)));
		jdbcTemplate.update("UPDATE panel_access SET session_expires_at = now() - interval '1 second'");
		mockMvc.perform(get(COMPANIES).cookie(session)).andExpect(status().isUnauthorized());
	}

	@Test
	void administradorDesativadoPerdeATelaNaHora() throws Exception {
		Cookie session = enter(newLink());
		mockMvc.perform(get(COMPANIES).cookie(session)).andExpect(status().isOk());
		jdbcTemplate.update("UPDATE admin_user SET active = false WHERE external_subject = ?", subject);
		mockMvc.perform(get(COMPANIES).cookie(session)).andExpect(status().isUnauthorized());
	}

	@Test
	void sairEncerraASessaoNoServidor() throws Exception {
		Cookie session = enter(newLink());
		mockMvc.perform(own(delete(SESSION)).cookie(session)).andExpect(status().isNoContent());
		mockMvc.perform(get(COMPANIES).cookie(session)).andExpect(status().isUnauthorized());
	}

	@Test
	void semSessaoSoAPaginaDeEntradaAparece() throws Exception {
		mockMvc.perform(get("/painel/acesso.html")).andExpect(status().isOk());
		for (String page : List.of("/painel", "/painel/index.html", "/painel/panel.js", "/painel/cities.json")) {
			mockMvc.perform(get(page)).andExpect(status().isFound())
					.andExpect(header().string("Location", "https://fiscal.exemplo.com.br/simplify/painel/acesso.html"));
		}
		mockMvc.perform(get(COMPANIES)).andExpect(status().isUnauthorized());
		mockMvc.perform(get(COMPANIES).header("Authorization", person(AdminRole.FISCAL_ADMIN, List.of("pwd", "otp")))).andExpect(status().isUnauthorized());
	}

	@Test
	void sessaoDaTelaNaoAbreAApiNemAceitaPedidoDeOutroSite() throws Exception {
		Cookie session = enter(newLink());
		mockMvc.perform(get("/api/v1/admin/companies").cookie(session)).andExpect(status().isUnauthorized());
		mockMvc.perform(post(COMPANIES).cookie(session).header("Origin", "https://outro.com").contentType("application/json").content("{}")).andExpect(status().isForbidden());
		mockMvc.perform(post(COMPANIES).cookie(session).contentType("application/json").content("{}")).andExpect(status().isForbidden());
	}

	@Test
	void codigosNaoFicamNoBancoEOCookieEProtegido() throws Exception {
		String link = newLink();
		String cookie = mockMvc.perform(own(post(SESSION)).content("{\"token\":\"" + link + "\"}")).andReturn().getResponse().getHeader("Set-Cookie");
		assertThat(cookie).contains("HttpOnly", "Secure", "SameSite=Strict", "Path=/simplify/painel", "Max-Age=1800");
		String session = cookie.substring(cookie.indexOf('=') + 1, cookie.indexOf(';'));
		assertThat(jdbcTemplate.queryForList("SELECT * FROM panel_access").toString()).doesNotContain(link).doesNotContain(session);
	}

	@Test
	void enderecoPublicoSemHttpsSoValeNoProprioComputador() {
		Duration minute = Duration.ofMinutes(1);
		assertThatThrownBy(() -> new PanelProperties(URI.create("http://fiscal.exemplo.com.br"), minute, minute)).isInstanceOf(IllegalArgumentException.class);
		assertThat(new PanelProperties(URI.create("http://localhost:8081/simplify/"), minute, minute).page("x")).isEqualTo("http://localhost:8081/simplify/painel/x");
	}

	private static MockMultipartHttpServletRequestBuilder certificate(String company, String name, String password) {
		MockMultipartHttpServletRequestBuilder request = multipart(HttpMethod.PUT, company + "/certificate").file(new MockMultipartFile("file", TestCertificates.pkcs12(name)));
		request.param("password", password).header("Origin", "https://fiscal.exemplo.com.br");
		return request;
	}

	private String newLink() throws Exception {
		return link(person(AdminRole.FISCAL_ADMIN, List.of("pwd", "otp")));
	}

	private String link(String authorization) throws Exception {
		String response = mockMvc.perform(post(LINKS).header("Authorization", authorization)).andExpect(status().isCreated())
				.andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store"))).andReturn().getResponse().getContentAsString();
		String url = objectMapper.readTree(response).get("url").asString();
		assertThat(url).startsWith("https://fiscal.exemplo.com.br/simplify/painel/acesso.html#");
		return url.substring(url.indexOf('#') + 1);
	}

	private String person(AdminRole role, List<String> methods) {
		adminUserRepository.save(new AdminUser(subject, "Pessoa de Teste", role));
		return "Bearer " + TestTokens.INSTANCE.administrator(subject, methods);
	}

	private String token(String existing) {
		return "Bearer " + TestTokens.INSTANCE.administrator(existing, List.of("pwd", "otp"));
	}

	private Cookie enter(String link) throws Exception {
		return mockMvc.perform(own(post(SESSION)).content("{\"token\":\"" + link + "\"}")).andExpect(status().isNoContent()).andReturn().getResponse()
				.getCookie("fiscal_panel");
	}

	private void refuse(String link) throws Exception {
		mockMvc.perform(own(post(SESSION)).content("{\"token\":\"" + link + "\"}")).andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("invalid_panel_link")).andExpect(header().doesNotExist("Set-Cookie"));
	}

	private static MockHttpServletRequestBuilder own(MockHttpServletRequestBuilder builder) {
		return builder.header("Origin", "https://fiscal.exemplo.com.br").contentType("application/json");
	}

}
