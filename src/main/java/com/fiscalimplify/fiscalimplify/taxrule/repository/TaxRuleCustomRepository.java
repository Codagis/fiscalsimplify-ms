package com.fiscalimplify.fiscalimplify.taxrule.repository;

import com.fiscalimplify.fiscalimplify.taxrule.entity.TaxRule;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxContext;
import java.util.Optional;
import java.util.UUID;

/**
 * Localiza a regra aplicável a um item e detecta regras sobrepostas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface TaxRuleCustomRepository {

	Optional<UUID> findApplicable(UUID companyId, String productCode, String ncm, TaxContext context);

	boolean existsOverlap(TaxRule rule);

}
