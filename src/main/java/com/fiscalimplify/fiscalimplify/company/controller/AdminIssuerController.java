package com.fiscalimplify.fiscalimplify.company.controller;

import com.fiscalimplify.fiscalimplify.certificate.service.CompanyArchive;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerDto;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerRequest;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerSummaryDto;
import com.fiscalimplify.fiscalimplify.company.dto.NfeSettingRequest;
import com.fiscalimplify.fiscalimplify.company.service.IssuerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Administração das empresas emitentes. Mudar para produção exige login recente com segundo fator.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RestController
@RequestMapping("/api/v1/admin/companies")
@PreAuthorize("hasRole('FISCAL_ADMIN')")
@RequiredArgsConstructor
@Validated
public class AdminIssuerController {

	private final IssuerService issuerService;

	private final CompanyArchive companyArchive;

	@GetMapping
	public Page<IssuerSummaryDto> search(@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return issuerService.search(page, size);
	}

	@GetMapping("/{companyId}")
	public IssuerDto find(@PathVariable UUID companyId) {
		return issuerService.describe(companyId);
	}

	@PostMapping
	public ResponseEntity<IssuerDto> register(@Valid @RequestBody IssuerRequest request) {
		UUID id = issuerService.register(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(id);
		return ResponseEntity.created(location).body(issuerService.describe(id));
	}

	@PutMapping("/{companyId}")
	public IssuerDto update(@PathVariable UUID companyId, @Valid @RequestBody IssuerRequest request) {
		issuerService.update(companyId, request);
		companyArchive.refresh(companyId);
		return issuerService.describe(companyId);
	}

	@PutMapping("/{companyId}/nfe-settings")
	@PreAuthorize("hasRole('FISCAL_ADMIN') and (hasAuthority('STEP_UP') or #request.environment().isHomologation())")
	public IssuerDto configure(@PathVariable UUID companyId, @Valid @RequestBody NfeSettingRequest request) {
		issuerService.configure(companyId, request);
		return issuerService.describe(companyId);
	}

}
