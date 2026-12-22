package com.fiscalimplify.fiscalimplify.company.controller;

import com.fiscalimplify.fiscalimplify.company.dto.IssuerDto;
import com.fiscalimplify.fiscalimplify.company.service.IssuerService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Dados da empresa para as aplicações vinculadas, com a prontidão para emitir.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RestController
@RequestMapping("/api/v1/companies/{companyId}")
@RequiredArgsConstructor
public class IssuerController {

	private final IssuerService issuerService;

	@GetMapping
	@PreAuthorize("hasAuthority('SCOPE_company:read')")
	public IssuerDto find(@PathVariable UUID companyId) {
		return issuerService.describe(companyId);
	}

}
