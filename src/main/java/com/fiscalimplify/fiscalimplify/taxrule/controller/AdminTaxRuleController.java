package com.fiscalimplify.fiscalimplify.taxrule.controller;

import com.fiscalimplify.fiscalimplify.taxrule.dto.CloseTaxRuleRequest;
import com.fiscalimplify.fiscalimplify.taxrule.dto.TaxRuleDto;
import com.fiscalimplify.fiscalimplify.taxrule.dto.TaxRuleRequest;
import com.fiscalimplify.fiscalimplify.taxrule.service.TaxRuleService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Manutenção das regras tributárias pela administração e pela contabilidade.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RestController
@RequestMapping("/api/v1/admin/companies/{companyId}/tax-rules")
@PreAuthorize("hasAnyRole('FISCAL_ADMIN', 'FISCAL_ACCOUNTANT')")
@RequiredArgsConstructor
public class AdminTaxRuleController {

	private final TaxRuleService taxRuleService;

	@GetMapping
	public List<TaxRuleDto> search(@PathVariable UUID companyId) {
		return taxRuleService.search(companyId);
	}

	@PostMapping
	public ResponseEntity<TaxRuleDto> register(@PathVariable UUID companyId, @Valid @RequestBody TaxRuleRequest request) {
		TaxRuleDto rule = taxRuleService.register(companyId, request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(rule.id());
		return ResponseEntity.created(location).body(rule);
	}

	@PostMapping("/{ruleId}/closing")
	public TaxRuleDto close(@PathVariable UUID companyId, @PathVariable UUID ruleId, @Valid @RequestBody CloseTaxRuleRequest request) {
		return taxRuleService.close(companyId, ruleId, request.lastDay());
	}

}
