package com.fiscalimplify.fiscalimplify.taxrule.repository;

import com.fiscalimplify.fiscalimplify.commons.exception.ResourceNotFoundException;
import com.fiscalimplify.fiscalimplify.taxrule.entity.TaxRule;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Escrita e leitura das regras tributárias.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface TaxRuleRepository extends JpaRepository<TaxRule, UUID>, TaxRuleCustomRepository {

	Optional<TaxRule> findByIdAndCompanyId(UUID id, UUID companyId);

	List<TaxRule> findByCompanyIdOrderByValidFromDescIdDesc(UUID companyId);

	default TaxRule getRequired(UUID companyId, UUID id) {
		return findByIdAndCompanyId(id, companyId).orElseThrow(() -> new ResourceNotFoundException("Regra tributária não encontrada."));
	}

}
