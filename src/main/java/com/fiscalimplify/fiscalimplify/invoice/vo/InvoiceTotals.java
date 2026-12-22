package com.fiscalimplify.fiscalimplify.invoice.vo;

import com.fiscalimplify.fiscalimplify.taxrule.vo.DestinationTaxation;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IbsCbsTaxation;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ItemTaxation;
import com.fiscalimplify.fiscalimplify.taxrule.vo.Percentages;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Totais da nota, sempre pela soma exata dos itens.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record InvoiceTotals(BigDecimal icmsBase, BigDecimal icms, BigDecimal povertyFund, BigDecimal destinationPovertyFund,
		BigDecimal destinationIcms, BigDecimal substitutionBase, BigDecimal substitution, BigDecimal substitutionPovertyFund,
		BigDecimal products, BigDecimal freight, BigDecimal insurance, BigDecimal discount, BigDecimal other, BigDecimal ipi,
		BigDecimal pis, BigDecimal cofins, BigDecimal ibsCbsBase, BigDecimal ibsState, BigDecimal ibsCity, BigDecimal cbs,
		BigDecimal simplesIbs, BigDecimal simplesCbs, BigDecimal total) {

	public static InvoiceTotals of(List<InvoiceLine> lines) {
		return new InvoiceTotals(
				sum(lines, tax -> tax.icms().own().base()),
				sum(lines, tax -> tax.icms().own().amount()),
				sum(lines, tax -> tax.icms().povertyFund().amount()),
				sumDestination(lines, destination -> destination.povertyFund().amount()),
				sumDestination(lines, DestinationTaxation::amount),
				sum(lines, tax -> tax.icms().substitution().base()),
				sum(lines, tax -> tax.icms().substitution().amount()),
				sum(lines, tax -> tax.icms().substitutionPovertyFund().amount()),
				sum(lines, tax -> tax.amounts().gross()),
				sum(lines, tax -> tax.amounts().freight()),
				sum(lines, tax -> tax.amounts().insurance()),
				sum(lines, tax -> tax.amounts().discount()),
				sum(lines, tax -> tax.amounts().other()),
				sum(lines, tax -> tax.ipi().amount()),
				sum(lines, tax -> tax.pis().amount()),
				sum(lines, tax -> tax.cofins().amount()),
				sumRegular(lines, IbsCbsTaxation::base),
				sumRegular(lines, tax -> tax.ibsState().amount()),
				sumRegular(lines, tax -> tax.ibsCity().amount()),
				sumRegular(lines, tax -> tax.cbs().amount()),
				sumIbsCbs(lines, tax -> tax.simplesIbs().amount()),
				sumIbsCbs(lines, tax -> tax.simplesCbs().amount()),
				sum(lines, ItemTaxation::total));
	}

	private static BigDecimal sum(List<InvoiceLine> lines, Function<ItemTaxation, BigDecimal> value) {
		return lines.stream().map(InvoiceLine::taxation).map(value).reduce(Percentages.zero(), BigDecimal::add);
	}

	private static BigDecimal sumDestination(List<InvoiceLine> lines, Function<DestinationTaxation, BigDecimal> value) {
		return lines.stream().map(line -> line.taxation().destination()).filter(Objects::nonNull).map(value)
				.reduce(Percentages.zero(), BigDecimal::add);
	}

	private static BigDecimal sumIbsCbs(List<InvoiceLine> lines, Function<IbsCbsTaxation, BigDecimal> value) {
		return lines.stream().map(line -> line.taxation().ibsCbs()).filter(Objects::nonNull).map(value)
				.reduce(Percentages.zero(), BigDecimal::add);
	}

	private static BigDecimal sumRegular(List<InvoiceLine> lines, Function<IbsCbsTaxation, BigDecimal> value) {
		return sumIbsCbs(lines.stream().filter(line -> line.taxation().definition().ibsCbs() != null
				&& line.taxation().definition().ibsCbs().hasRegularTax()).toList(), value);
	}

}
