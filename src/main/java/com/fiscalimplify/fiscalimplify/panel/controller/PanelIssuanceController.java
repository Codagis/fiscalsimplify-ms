package com.fiscalimplify.fiscalimplify.panel.controller;

import com.fiscalimplify.fiscalimplify.certificate.dto.CertificateDto;
import com.fiscalimplify.fiscalimplify.certificate.service.CertificateVault;
import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerDto;
import com.fiscalimplify.fiscalimplify.company.dto.NextNumberDto;
import com.fiscalimplify.fiscalimplify.company.dto.NfeSettingRequest;
import com.fiscalimplify.fiscalimplify.company.service.IssuerService;
import com.fiscalimplify.fiscalimplify.security.dto.ApiClientRequest;
import com.fiscalimplify.fiscalimplify.security.dto.CompanyApiClientDto;
import com.fiscalimplify.fiscalimplify.security.service.ApiClientService;
import com.fiscalimplify.fiscalimplify.taxrule.dto.CloseTaxRuleRequest;
import com.fiscalimplify.fiscalimplify.taxrule.dto.TaxRuleDto;
import com.fiscalimplify.fiscalimplify.taxrule.dto.TaxRuleRequest;
import com.fiscalimplify.fiscalimplify.taxrule.service.TaxRuleService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Certificado, numeração, tributação e aplicações de uma empresa na tela. O login recente com segundo fator é
 * exigido ao gerar o link que abre a sessão.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RestController
@RequestMapping("/painel/api/companies/{companyId}")
@PreAuthorize("hasRole('PANEL_ADMIN')")
@Hidden
@RequiredArgsConstructor
@Validated
public class PanelIssuanceController {

	private final IssuerService issuerService;

	private final CertificateVault certificateVault;

	private final TaxRuleService taxRuleService;

	private final ApiClientService apiClientService;

	@GetMapping("/status")
	public IssuerDto describe(@PathVariable UUID companyId) {
		return issuerService.describe(companyId);
	}

	@GetMapping("/certificate")
	public CertificateDto findCertificate(@PathVariable UUID companyId) {
		return certificateVault.describe(companyId);
	}

	@PutMapping(path = "/certificate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public CertificateDto storeCertificate(@PathVariable UUID companyId, @RequestPart("file") MultipartFile file,
			@RequestParam("password") String password) throws IOException {
		return certificateVault.store(companyId, file.getBytes(), password);
	}

	@PutMapping("/nfe-settings")
	public IssuerDto configure(@PathVariable UUID companyId, @Valid @RequestBody NfeSettingRequest request) {
		issuerService.configure(companyId, request);
		return issuerService.describe(companyId);
	}

	@GetMapping("/next-number")
	public NextNumberDto findNextNumber(@PathVariable UUID companyId, @RequestParam @Min(0) @Max(889) int series,
			@RequestParam FiscalEnvironment environment) {
		return issuerService.findNextNumber(companyId, series, environment);
	}

	@GetMapping("/tax-rules")
	public List<TaxRuleDto> searchTaxRules(@PathVariable UUID companyId) {
		return taxRuleService.search(companyId);
	}

	@PostMapping("/tax-rules")
	@ResponseStatus(HttpStatus.CREATED)
	public TaxRuleDto registerTaxRule(@PathVariable UUID companyId, @Valid @RequestBody TaxRuleRequest request) {
		return taxRuleService.register(companyId, request);
	}

	@PostMapping("/tax-rules/{ruleId}/closing")
	public TaxRuleDto closeTaxRule(@PathVariable UUID companyId, @PathVariable UUID ruleId, @Valid @RequestBody CloseTaxRuleRequest request) {
		return taxRuleService.close(companyId, ruleId, request.lastDay());
	}

	@GetMapping("/api-clients")
	public List<CompanyApiClientDto> searchApplications(@PathVariable UUID companyId) {
		return apiClientService.searchByCompany(companyId);
	}

	@PostMapping("/api-clients")
	@ResponseStatus(HttpStatus.CREATED)
	public void registerApplication(@PathVariable UUID companyId, @Valid @RequestBody ApiClientRequest request) {
		apiClientService.registerLinked(request, companyId);
	}

	@PutMapping("/api-clients/{apiClientId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void linkApplication(@PathVariable UUID companyId, @PathVariable UUID apiClientId) {
		apiClientService.link(apiClientId, companyId);
	}

	@DeleteMapping("/api-clients/{apiClientId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void unlinkApplication(@PathVariable UUID companyId, @PathVariable UUID apiClientId) {
		apiClientService.unlink(apiClientId, companyId);
	}

}
