package com.fiscalimplify.fiscalimplify.panel.controller;

import com.fiscalimplify.fiscalimplify.certificate.service.CompanyArchive;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerDto;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerRequest;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerSummaryDto;
import com.fiscalimplify.fiscalimplify.company.service.IssuerService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cadastro de empresas da tela, com as mesmas regras da API administrativa.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RestController
@RequestMapping("/painel/api/companies")
@PreAuthorize("hasRole('PANEL_ADMIN')")
@Hidden
@RequiredArgsConstructor
@Validated
public class PanelCompanyController {

	private final IssuerService issuerService;

	private final CompanyArchive companyArchive;

	@GetMapping
	public Page<IssuerSummaryDto> search(@RequestParam(defaultValue = "0") @Min(0) int page) {
		int pageSize = 50;
		return issuerService.search(page, pageSize);
	}

	@GetMapping("/{companyId}")
	public IssuerRequest findRegistration(@PathVariable UUID companyId) {
		return issuerService.findRegistration(companyId);
	}

	@PostMapping
	public ResponseEntity<IssuerDto> register(@Valid @RequestBody IssuerRequest request) {
		UUID id = issuerService.register(request);
		return ResponseEntity.created(URI.create("companies/" + id)).body(issuerService.describe(id));
	}

	@PutMapping("/{companyId}")
	public IssuerDto update(@PathVariable UUID companyId, @Valid @RequestBody IssuerRequest request) {
		issuerService.update(companyId, request);
		companyArchive.refresh(companyId);
		return issuerService.describe(companyId);
	}

}
