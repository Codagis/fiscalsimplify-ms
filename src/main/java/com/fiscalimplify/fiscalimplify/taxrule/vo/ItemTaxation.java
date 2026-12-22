package com.fiscalimplify.fiscalimplify.taxrule.vo;

import java.math.BigDecimal;

/**
 * Resultado completo do cálculo de um item, gravado junto com a nota emitida.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record ItemTaxation(TaxDefinition definition, ItemAmounts amounts, IcmsTaxation icms, DestinationTaxation destination,
		RatedTax ipi, RatedTax pis, RatedTax cofins, IbsCbsTaxation ibsCbs) {

	public BigDecimal total() {
		return amounts.operationValue()
				.add(icms.substitution().amount())
				.add(icms.substitutionPovertyFund().amount())
				.add(ipi.amount());
	}

}
