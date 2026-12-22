package com.fiscalimplify.fiscalimplify.taxrule.service;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import com.fiscalimplify.fiscalimplify.commons.exception.ResourceConflictException;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import com.fiscalimplify.fiscalimplify.company.service.IssuerService;
import com.fiscalimplify.fiscalimplify.taxrule.dto.TaxRuleDto;
import com.fiscalimplify.fiscalimplify.taxrule.dto.TaxRuleRequest;
import com.fiscalimplify.fiscalimplify.taxrule.entity.TaxRule;
import com.fiscalimplify.fiscalimplify.taxrule.enums.OperationScope;
import com.fiscalimplify.fiscalimplify.taxrule.enums.RecipientType;
import com.fiscalimplify.fiscalimplify.taxrule.repository.TaxRuleRepository;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxContext;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxDefinition;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastro das regras tributárias e escolha da regra de cada item. Sem regra, a emissão para com 422.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TaxRuleService {

	private final TaxRuleRepository taxRuleRepository;

	private final IssuerService issuerService;

	private final TaxDefinitionValidator validator;

	private final CearaTaxPolicy cearaTaxPolicy;

	public TaxRuleDto register(UUID companyId, TaxRuleRequest request) {
		TaxRule rule = new TaxRule(companyId, request.productCode(), request.ncm(), request.operationScope(), request.recipientType(),
				request.destinationState(), request.validFrom(), request.validTo(), request.definition());
		validator.requireValid(rule.getDefinition(), contextOf(rule));
		if (taxRuleRepository.existsOverlap(rule)) {
			throw new ResourceConflictException("tax_rule_overlap", "Já existe uma regra igual vigente no período. Encerre a anterior primeiro.");
		}
		return describe(taxRuleRepository.save(rule));
	}

	public TaxRuleDto close(UUID companyId, UUID ruleId, LocalDate lastDay) {
		TaxRule rule = taxRuleRepository.getRequired(companyId, ruleId);
		rule.closeAt(lastDay);
		return describe(rule);
	}

	@Transactional(readOnly = true)
	public List<TaxRuleDto> search(UUID companyId) {
		return taxRuleRepository.findByCompanyIdOrderByValidFromDescIdDesc(companyId).stream().map(this::describe).toList();
	}

	@Transactional(readOnly = true)
	public TaxDefinition resolve(UUID companyId, String productCode, String ncm, TaxContext context) {
		return taxRuleRepository.findApplicable(companyId, productCode, ncm, context)
				.map(id -> taxRuleRepository.getRequired(companyId, id).getDefinition())
				.orElseThrow(() -> new DomainRuleViolationException("tax_rule_not_found",
						"Não há regra tributária para o produto %s (NCM %s), operação %s para %s, destinatário %s.".formatted(productCode, ncm,
								context.scope().getLabel().toLowerCase(Locale.ROOT), context.destinationState(),
								context.recipientType().getLabel().toLowerCase(Locale.ROOT))));
	}

	private TaxRuleDto describe(TaxRule rule) {
		return new TaxRuleDto(rule.getId(), rule.getProductCode(), rule.getNcm(), rule.getOperationScope(), rule.getRecipientType(),
				rule.getDestinationState(), rule.getValidFrom(), rule.getValidTo(), rule.getDefinition(),
				cearaTaxPolicy.review(rule.getDefinition(), contextOf(rule)));
	}

	private TaxContext contextOf(TaxRule rule) {
		Issuer issuer = issuerService.requireReady(rule.getCompanyId());
		BrazilianState destination = Optional.ofNullable(rule.getDestinationState()).orElseGet(() -> anyDestination(rule, issuer.getState()));
		DomainGuard.require(OperationScope.between(issuer.getState(), destination) == rule.getOperationScope(), "invalid_destination_state",
				"A UF de destino não combina com o alcance da operação.");
		return new TaxContext(issuer.getTaxRegime(), issuer.getIbsCbsRegimeCode(), issuer.getIcmsBaseIncludesIbsCbs(), issuer.getState(),
				destination, rule.getRecipientType(), rule.getRecipientType() == RecipientType.NON_TAXPAYER, rule.getValidFrom());
	}

	private BrazilianState anyDestination(TaxRule rule, BrazilianState origin) {
		return Arrays.stream(BrazilianState.values())
				.filter(state -> OperationScope.between(origin, state) == rule.getOperationScope())
				.findFirst()
				.orElseThrow();
	}

}
