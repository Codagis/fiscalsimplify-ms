package com.fiscalimplify.fiscalimplify.invoice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.company.service.IssuerService;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.ItemRequest;
import com.fiscalimplify.fiscalimplify.invoice.repository.InvoiceNumberRepository;
import com.fiscalimplify.fiscalimplify.security.enums.AdminRole;
import com.fiscalimplify.fiscalimplify.sefaz.xml.NfeSchemaValidator;
import com.fiscalimplify.fiscalimplify.sefaz.xml.XmlSupport;
import com.fiscalimplify.fiscalimplify.support.Samples;
import com.fiscalimplify.fiscalimplify.support.SecurityTestSupport;
import com.fiscalimplify.fiscalimplify.support.SefazStub;
import com.fiscalimplify.fiscalimplify.support.SignatureCheck;
import com.fiscalimplify.fiscalimplify.support.TestCertificates;
import com.fiscalimplify.fiscalimplify.taxrule.dto.TaxRuleRequest;
import com.fiscalimplify.fiscalimplify.taxrule.enums.OperationScope;
import com.fiscalimplify.fiscalimplify.taxrule.enums.RecipientType;
import com.fiscalimplify.fiscalimplify.taxrule.vo.DestinationDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IcmsDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxDefinition;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionTemplate;
import org.w3c.dom.Document;
import tools.jackson.databind.JsonNode;

/**
 * Emissão de ponta a ponta pela API, com TLS mútuo e uma SEFAZ simulada que confere a assinatura.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
class InvoiceFlowTests extends SecurityTestSupport {

	private static UUID company;

	private static String token;

	@Autowired
	private IssuerService issuerService;

	@Autowired
	private NfeSchemaValidator schemaValidator;

	@Autowired
	private InvoiceNumberRepository numberRepository;

	@Autowired
	private TransactionTemplate transactionTemplate;

	@BeforeEach
	void prepareCompany() throws Exception {
		SefazStub.INSTANCE.reset();
		if (company != null) {
			return;
		}
		String created = mockMvc.perform(post("/api/v1/admin/companies").header("Authorization", admin()).contentType("application/json")
				.content(objectMapper.writeValueAsString(Samples.company(TestCertificates.FIRST_CNPJ, 3)))).andExpect(status().isCreated())
				.andExpect(jsonPath("$.readyToIssue").value(false)).andReturn().getResponse().getContentAsString();
		company = UUID.fromString(objectMapper.readTree(created).get("id").asString());
		upload("second").andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("certificate_owner_mismatch"));
		upload("expired").andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("certificate_expired"));
		upload("first").andExpect(status().isOk());
		upload("first").andExpect(status().isOk());
		token = application(ALL_SCOPES, company);
	}

	@Test
	void emiteGuardaEEntregaOXmlAutorizado() throws Exception {
		JsonNode invoice = issue("emite", Samples.sale());
		assertThat(invoice.get("status").asString()).isEqualTo("AUTHORIZED");
		assertThat(invoice.get("protocol").asString()).isEqualTo("323260000000001");
		byte[] xml = mockMvc.perform(get(path("/" + invoice.get("id").asString() + "/xml")).header("Authorization", token)).andExpect(status().isOk())
				.andReturn().getResponse().getContentAsByteArray();
		Document document = XmlSupport.parse(new String(xml, StandardCharsets.UTF_8));
		assertThat(document.getDocumentElement().getLocalName()).isEqualTo("nfeProc");
		assertThat(XmlSupport.text(XmlSupport.find(document, "dest").orElseThrow(), "xNome")).contains("NF-E EMITIDA EM AMBIENTE DE HOMOLOGACAO - SEM VALOR FISCAL");
		assertThat(SignatureCheck.isValid(document, TestCertificates.credential("first").certificate())).isTrue();
		schemaValidator.requireValid(XmlSupport.write(XmlSupport.find(document, "NFe").orElseThrow()));
		assertThat(jdbcTemplate.queryForObject("SELECT pending_xml IS NULL AND NOT storage_pending FROM invoice WHERE id = CAST(? AS uuid)", Boolean.class,
				invoice.get("id").asString())).isTrue();
		byte[] danfe = mockMvc.perform(get(path("/" + invoice.get("id").asString() + "/danfe")).header("Authorization", token)).andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().contentType("application/pdf"))
				.andReturn().getResponse().getContentAsByteArray();
		assertThat(new String(danfe, StandardCharsets.ISO_8859_1)).startsWith("%PDF-");
		mockMvc.perform(get(path("/access-key/" + invoice.get("accessKey").asString())).header("Authorization", token)).andExpect(status().isOk());
		mockMvc.perform(get(path("?status=AUTHORIZED&externalReference=pedido-1")).header("Authorization", token)).andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].status").value("AUTHORIZED"));
	}

	@Test
	void consultaStatusDaSefazComOCertificadoDaEmpresa() throws Exception {
		mockMvc.perform(get("/api/v1/companies/" + company + "/sefaz/status").header("Authorization", token)).andExpect(status().isOk())
				.andExpect(jsonPath("$.operating").value(true));
	}

	@Test
	void mesmoIdempotencyKeyNaoEmiteDeNovoERecusaPedidoDiferente() throws Exception {
		JsonNode first = issue("repetido", Samples.sale());
		JsonNode second = issue("repetido", Samples.sale());
		assertThat(second.get("id")).isEqualTo(first.get("id"));
		assertThat(SefazStub.INSTANCE.received()).containsExactly("AUTHORIZATION");
		InvoiceRequest different = Samples.invoice(Samples.taxpayer(), false, "200.00", Samples.item(Samples.internal()), Samples.item(Samples.internal()));
		send("repetido", different).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("idempotency_key_reused"));
	}

	@Test
	void notaRejeitadaECorrigidaMantemONumero() throws Exception {
		SefazStub.INSTANCE.behave(SefazStub.Behavior.REJECT);
		JsonNode rejected = issue("rejeitada", Samples.sale());
		assertThat(rejected.get("status").asString()).isEqualTo("REJECTED");
		assertThat(rejected.get("statusCode").asString()).isEqualTo("778");
		mockMvc.perform(get(path("/" + rejected.get("id").asString() + "/danfe")).header("Authorization", token)).andExpect(status().isUnprocessableContent());
		SefazStub.INSTANCE.behave(SefazStub.Behavior.AUTHORIZE);
		JsonNode resent = resend(rejected, status().isOk());
		assertThat(resent.get("status").asString()).isEqualTo("AUTHORIZED");
		assertThat(resent.get("number")).isEqualTo(rejected.get("number"));
		assertThat(resent.get("accessKey")).isNotEqualTo(rejected.get("accessKey"));
	}

	@Test
	void notaDenegadaBloqueiaONumero() throws Exception {
		SefazStub.INSTANCE.behave(SefazStub.Behavior.DENY);
		JsonNode denied = issue("denegada", Samples.sale());
		assertThat(denied.get("numberBlocked").asBoolean()).isTrue();
		assertThat(resend(denied, status().isUnprocessableContent()).get("code").asString()).isEqualTo("number_blocked");
	}

	@Test
	void quedaDepoisDaAutorizacaoEResolvidaPelaConsultaSemReenviar() throws Exception {
		SefazStub.INSTANCE.behave(SefazStub.Behavior.AUTHORIZE_AND_DROP);
		JsonNode pending = issue("queda-depois", Samples.sale());
		assertThat(pending.get("status").asString()).isEqualTo("PROCESSING");
		assertThat(sync(pending).get("status").asString()).isEqualTo("AUTHORIZED");
		assertThat(SefazStub.INSTANCE.received()).containsExactly("AUTHORIZATION", "PROTOCOL_QUERY");
	}

	@Test
	void quedaAntesDeProcessarReenviaAMesmaNota() throws Exception {
		SefazStub.INSTANCE.behave(SefazStub.Behavior.DROP);
		JsonNode pending = issue("queda-antes", Samples.sale());
		SefazStub.INSTANCE.behave(SefazStub.Behavior.AUTHORIZE);
		JsonNode done = sync(pending);
		assertThat(done.get("status").asString()).isEqualTo("AUTHORIZED");
		assertThat(done.get("accessKey")).isEqualTo(pending.get("accessKey"));
		assertThat(SefazStub.INSTANCE.received()).containsExactly("AUTHORIZATION", "PROTOCOL_QUERY", "AUTHORIZATION");
	}

	@Test
	void duplicidadeEConcluidaPelaConsulta() throws Exception {
		SefazStub.INSTANCE.behave(SefazStub.Behavior.DUPLICATE);
		assertThat(issue("duplicada", Samples.sale()).get("status").asString()).isEqualTo("AUTHORIZED");
	}

	@Test
	void servicoParalisadoNaoViraRejeicao() throws Exception {
		SefazStub.INSTANCE.behave(SefazStub.Behavior.SERVICE_DOWN);
		JsonNode pending = issue("paralisado", Samples.sale());
		assertThat(pending.get("status").asString()).isEqualTo("PROCESSING");
		assertThat(pending.get("statusCode").asString()).isEqualTo("108");
	}

	@Test
	void protocoloDeOutroDocumentoNaoAutorizaANota() throws Exception {
		SefazStub.INSTANCE.behave(SefazStub.Behavior.WRONG_DIGEST);
		send("digest", Samples.sale()).andExpect(status().isBadGateway()).andExpect(jsonPath("$.code").value("sefaz_protocol_mismatch"));
	}

	@Test
	void falhaAntesDoEnvioNaoConsomeNumero() throws Exception {
		long before = issue("lacuna-antes", Samples.sale()).get("number").asLong();
		ItemRequest invalid = new ItemRequest("SKU-1", "Produto \u4e2d", "61091000", null, "UN", Samples.number("2"), Samples.number("50"), null, null, null, Samples.internal());
		send("lacuna", Samples.invoice(Samples.taxpayer(), false, "100.00", invalid)).andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("invalid_nfe_layout"));
		assertThat(issue("lacuna-depois", Samples.sale()).get("number").asLong()).isEqualTo(before + 1);
	}

	@Test
	void numeracaoSimultaneaNaoRepeteNemSalta() throws Exception {
		try (ExecutorService executor = Executors.newFixedThreadPool(5)) {
			List<Callable<Long>> tasks = IntStream.range(0, 100).mapToObj(position -> (Callable<Long>) () ->
					transactionTemplate.execute(status -> numberRepository.reserve(company, 77, FiscalEnvironment.HOMOLOGATION))).toList();
			List<Long> numbers = new ArrayList<>();
			for (Future<Long> result : executor.invokeAll(tasks)) {
				numbers.add(result.get());
			}
			assertThat(numbers.stream().sorted().toList()).isEqualTo(java.util.stream.LongStream.rangeClosed(1, 100).boxed().toList());
		}
	}

	@Test
	void semRegraTributariaNaoEmiteEComRegraCadastradaEmite() throws Exception {
		InvoiceRequest request = Samples.invoice(Samples.taxpayer(), false, "100.00", new ItemRequest("SKU-REGRA", "Produto", "61091000", "7891000315507", "UN",
				Samples.number("1"), Samples.number("100"), null, null, null, null));
		send("sem-regra", request).andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("tax_rule_not_found"));
		String rule = objectMapper.writeValueAsString(new TaxRuleRequest("SKU-REGRA", null, OperationScope.INTRASTATE, RecipientType.TAXPAYER, null,
				LocalDate.of(2026, 1, 1), null, Samples.internal()));
		String accountant = admin(AdminRole.FISCAL_ACCOUNTANT);
		String rules = "/api/v1/admin/companies/" + company + "/tax-rules";
		mockMvc.perform(post(rules).header("Authorization", accountant).contentType("application/json").content(rule)).andExpect(status().isCreated());
		mockMvc.perform(post(rules).header("Authorization", accountant).contentType("application/json").content(rule)).andExpect(status().isConflict());
		assertThat(issue("com-regra", request).get("status").asString()).isEqualTo("AUTHORIZED");
	}

	@Test
	void previaCalculaSemEnviarNemNumerar() throws Exception {
		TaxDefinition source = Samples.internal();
		TaxDefinition definition = new TaxDefinition("6108", "0", null, null, null,
				new IcmsDefinition("00", "3", Samples.number("12"), null, null, null, null), null,
				new DestinationDefinition(Samples.number("18"), Samples.number("12"), null, false), null, source.pis(), source.cofins(), source.ibsCbs(), null);
		InvoiceRequest request = Samples.invoice(Samples.consumerFrom("SP", "3550308", "São Paulo"), true, "100.00", Samples.item(definition));
		mockMvc.perform(post(path("/preview")).header("Authorization", token).contentType("application/json").content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isOk()).andExpect(jsonPath("$.totals.destinationIcms").value(6.00));
		assertThat(SefazStub.INSTANCE.received()).isEmpty();
	}

	@Test
	void pagamentoDiferenteDoTotalERecusado() throws Exception {
		send("pagamento", Samples.invoice(Samples.taxpayer(), false, "99.99", Samples.item(Samples.internal()))).andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("payment_total_mismatch"));
	}

	@Test
	void pedidoIncompletoListaOsCampos() throws Exception {
		mockMvc.perform(post(path("")).header("Authorization", token).header("Idempotency-Key", "vazio").contentType("application/json").content("{}"))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("validation_error")).andExpect(jsonPath("$.errors").isNotEmpty());
	}

	@Test
	void certificadoFicaCifradoESenhaNaoApareceNaAuditoria() {
		String audit = jdbcTemplate.queryForList("SELECT CAST(log AS text) FROM audit_change_log log", String.class).toString();
		assertThat(audit).doesNotContain(TestCertificates.PASSWORD, "<infNFe");
		String encrypted = jdbcTemplate.queryForObject("SELECT encrypted_password FROM company_certificate WHERE status = 'ACTIVE' AND company_id = ?", String.class, company);
		assertThat(audit).doesNotContain(encrypted);
	}

	private org.springframework.test.web.servlet.ResultActions upload(String name) throws Exception {
		return mockMvc.perform(multipart(org.springframework.http.HttpMethod.PUT, "/api/v1/admin/companies/" + company + "/certificate")
				.file(new MockMultipartFile("file", TestCertificates.pkcs12(name))).param("password", TestCertificates.PASSWORD).header("Authorization", admin()));
	}

	private String path(String suffix) {
		return "/api/v1/companies/" + company + "/nfe" + suffix;
	}

	private org.springframework.test.web.servlet.ResultActions send(String key, InvoiceRequest request) throws Exception {
		return mockMvc.perform(post(path("")).header("Authorization", token).header("Idempotency-Key", key).contentType("application/json")
				.content(objectMapper.writeValueAsString(request)));
	}

	private JsonNode issue(String key, InvoiceRequest request) throws Exception {
		return objectMapper.readTree(send(key, request).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
	}

	private JsonNode resend(JsonNode invoice, org.springframework.test.web.servlet.ResultMatcher expected) throws Exception {
		return objectMapper.readTree(mockMvc.perform(post(path("/" + invoice.get("id").asString() + "/resend")).header("Authorization", token)
				.contentType("application/json").content(objectMapper.writeValueAsString(Samples.sale()))).andExpect(expected).andReturn().getResponse().getContentAsString());
	}

	private JsonNode sync(JsonNode invoice) throws Exception {
		return objectMapper.readTree(mockMvc.perform(post(path("/" + invoice.get("id").asString() + "/sync")).header("Authorization", token))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
	}

}
