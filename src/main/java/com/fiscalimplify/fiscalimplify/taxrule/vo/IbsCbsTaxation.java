package com.fiscalimplify.fiscalimplify.taxrule.vo;

import java.math.BigDecimal;

/**
 * IBS e CBS calculados de um item, no regime regular e na composição do Simples.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record IbsCbsTaxation(RatedTax ibsState, RatedTax ibsCity, RatedTax cbs, RatedTax simplesIbs, RatedTax simplesCbs) {

	public BigDecimal base() {
		return ibsState.base();
	}

	public BigDecimal ibsAmount() {
		return ibsState.amount().add(ibsCity.amount());
	}

	public BigDecimal regularAmount() {
		return ibsAmount().add(cbs.amount());
	}

}
