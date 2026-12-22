package com.fiscalimplify.fiscalimplify.homologation.service;

import com.fiscalimplify.fiscalimplify.certificate.service.CertificateVault;
import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.commons.exception.ResourceConflictException;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.commons.vo.Cnpj;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerRequest;
import com.fiscalimplify.fiscalimplify.company.dto.NfeSettingRequest;
import com.fiscalimplify.fiscalimplify.company.repository.IssuerRepository;
import com.fiscalimplify.fiscalimplify.company.service.IssuerService;
import com.fiscalimplify.fiscalimplify.danfe.service.DanfeRenderer;
import com.fiscalimplify.fiscalimplify.homologation.config.HomologationRunnerProperties;
import com.fiscalimplify.fiscalimplify.homologation.vo.HomologationScript;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceDto;
import com.fiscalimplify.fiscalimplify.invoice.enums.InvoiceStatus;
import com.fiscalimplify.fiscalimplify.invoice.service.InvoiceService;
import com.fiscalimplify.fiscalimplify.sefaz.service.SefazGateway;
import com.fiscalimplify.fiscalimplify.sefaz.service.SefazTargetFactory;
import com.fiscalimplify.fiscalimplify.sefaz.vo.SefazReply;
import com.fiscalimplify.fiscalimplify.taxrule.dto.TaxRuleRequest;
import com.fiscalimplify.fiscalimplify.taxrule.service.TaxRuleService;
import jakarta.validation.Validator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Emite uma NF-e de teste sem Keycloak nem Cloudflare, usando os mesmos serviços da API. O ambiente é sempre
 * homologação: este caminho não emite nota com valor fiscal.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
@ConditionalOnProperty(name = "fiscalsimplify.homologation-runner.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class HomologationRunner implements ApplicationRunner {

	private final HomologationRunnerProperties properties;

	private final ObjectMapper objectMapper;

	private final Validator validator;

	private final IssuerRepository issuerRepository;

	private final IssuerService issuerService;

	private final CertificateVault certificateVault;

	private final TaxRuleService taxRuleService;

	private final SefazTargetFactory targetFactory;

	private final SefazGateway gateway;

	private final InvoiceService invoiceService;

	private final DanfeRenderer danfeRenderer;

	@Override
	public void run(ApplicationArguments arguments) throws IOException {
		Path file = Path.of(DomainGuard.notBlank(properties.file(), "O arquivo do roteiro de homologação"));
		HomologationScript script = objectMapper.readValue(Files.readAllBytes(file), HomologationScript.class);
		requireComplete(script);
		UUID companyId = prepareCompany(script.company());
		issuerService.configure(companyId, new NfeSettingRequest(script.series(), FiscalEnvironment.HOMOLOGATION, script.nextNumber()));
		Path certificate = file.toAbsolutePath().getParent().resolve(script.certificateFile());
		certificateVault.store(companyId, Files.readAllBytes(certificate), DomainGuard.notNull(properties.certificatePassword(), "A senha do certificado"));
		script.taxRules().forEach(rule -> registerRule(companyId, rule));
		SefazReply status = gateway.status(targetFactory.create(companyId, FiscalEnvironment.HOMOLOGATION));
		log.info("SEFAZ em homologação: {} {}", status.statusCode(), status.message());
		invoiceService.preview(companyId, script.invoice()).warnings().forEach(warning -> log.warn("Conferir: {}", warning));
		InvoiceDto invoice = invoiceService.issue(companyId, null, script.idempotencyKey(), script.invoice());
		report(companyId, invoice);
		if (InvoiceStatus.AUTHORIZED.name().equals(invoice.getStatus())) {
			saveDocuments(companyId, invoice, file.toAbsolutePath().getParent());
		}
	}

	private void saveDocuments(UUID companyId, InvoiceDto invoice, Path directory) throws IOException {
		byte[] xml = invoiceService.downloadXml(companyId, invoice.getId());
		Files.write(directory.resolve(invoice.getAccessKey() + "-procNFe.xml"), xml);
		Path danfe = Files.write(directory.resolve(invoice.getAccessKey() + "-danfe.pdf"), danfeRenderer.render(new String(xml, StandardCharsets.UTF_8)));
		log.info("XML e DANFE salvos em {}", danfe.getParent());
	}

	private void report(UUID companyId, InvoiceDto invoice) {
		log.info("Nota {} série {}: {} [{} {}]", invoice.getNumber(), invoice.getSeries(), invoice.getStatus(), invoice.getStatusCode(), invoice.getStatusMessage());
		log.info("Empresa {} | nota {} | chave {} | protocolo {}", companyId, invoice.getId(), invoice.getAccessKey(), invoice.getProtocol());
	}

	private void requireComplete(HomologationScript script) {
		String problems = validator.validate(script).stream()
				.map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
				.sorted()
				.collect(Collectors.joining("; "));
		DomainGuard.require(problems.isEmpty(), "invalid_homologation_script", "Roteiro incompleto: " + problems);
	}

	private UUID prepareCompany(IssuerRequest request) {
		return issuerRepository.findByCnpj(Cnpj.of(request.cnpj()).value())
				.map(existing -> {
					issuerService.update(existing.getId(), request);
					return existing.getId();
				})
				.orElseGet(() -> issuerService.register(request));
	}

	private void registerRule(UUID companyId, TaxRuleRequest rule) {
		try {
			taxRuleService.register(companyId, rule);
		}
		catch (ResourceConflictException exception) {
			log.info("Regra de {} mantida: já existe uma vigente no período.", Optional.ofNullable(rule.productCode()).orElse(rule.ncm()));
		}
	}

}
