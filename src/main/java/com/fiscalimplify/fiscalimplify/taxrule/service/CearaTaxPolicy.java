package com.fiscalimplify.fiscalimplify.taxrule.service;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.taxrule.enums.OperationScope;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxContext;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxDefinition;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Alíquotas de ICMS do Ceará (Lei 18.665/2023, art. 65): internas de 20%, 25% e 28%; interestaduais de 12%, ou 4%
 * para importados. Interestadual diferente é erro; interna diferente vira aviso, porque pode haver norma
 * específica.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
public class CearaTaxPolicy {

	private static final BigDecimal INTERSTATE = BigDecimal.valueOf(12);

	private static final BigDecimal IMPORTED = BigDecimal.valueOf(4);

	private static final Set<String> IMPORTED_ORIGINS = Set.of("1", "2", "3", "8");

	private static final List<BigDecimal> INTERNAL = List.of(BigDecimal.valueOf(20), BigDecimal.valueOf(25), BigDecimal.valueOf(28));

	public void requireValid(TaxDefinition definition, TaxContext context) {
		if (context.originState() != BrazilianState.CE || context.scope() != OperationScope.INTERSTATE) {
			return;
		}
		requireInterstate(definition.icms().rate(), definition.origin());
		Optional.ofNullable(definition.destination()).ifPresent(destination -> requireInterstate(destination.interstateRate(), definition.origin()));
	}

	public List<String> review(TaxDefinition definition, TaxContext context) {
		if (context.originState() != BrazilianState.CE || context.scope() != OperationScope.INTRASTATE) {
			return List.of();
		}
		List<String> warnings = new ArrayList<>();
		BigDecimal rate = definition.icms().rate();
		if (rate != null && INTERNAL.stream().noneMatch(expected -> expected.compareTo(rate) == 0)) {
			warnings.add("Alíquota interna de " + rate.toPlainString() + "% não está entre as do art. 65 da Lei 18.665/2023 do Ceará (20%, 25% e 28%). Confirme a norma.");
		}
		if (rate != null && rate.compareTo(INTERNAL.getFirst()) > 0 && definition.icms().povertyFundRate() == null) {
			warnings.add("Produto com alíquota acima de 20% no Ceará e sem FECOP informado. Confirme com a contabilidade.");
		}
		return List.copyOf(warnings);
	}

	private void requireInterstate(BigDecimal rate, String origin) {
		if (rate == null) {
			return;
		}
		boolean imported = rate.compareTo(IMPORTED) == 0 && IMPORTED_ORIGINS.contains(origin);
		DomainGuard.require(rate.compareTo(INTERSTATE) == 0 || imported, "invalid_interstate_rate",
				"Saída interestadual do Ceará usa 12%, ou 4% para mercadoria importada (origem 1, 2, 3 ou 8).");
	}

}
