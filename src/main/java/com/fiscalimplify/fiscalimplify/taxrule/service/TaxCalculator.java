package com.fiscalimplify.fiscalimplify.taxrule.service;

import com.fiscalimplify.fiscalimplify.taxrule.enums.IcmsGroup;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ContributionDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.DestinationDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.DestinationTaxation;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IbsCbsDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IbsCbsTaxation;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IcmsDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IcmsTaxation;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IpiDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ItemAmounts;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ItemTaxation;
import com.fiscalimplify.fiscalimplify.taxrule.vo.Percentages;
import com.fiscalimplify.fiscalimplify.taxrule.vo.RatedTax;
import com.fiscalimplify.fiscalimplify.taxrule.vo.SubstitutionDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxContext;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxDefinition;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Calcula os tributos de um item a partir da definição da contabilidade. Função pura: mesma entrada, mesmo
 * resultado.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
public class TaxCalculator {

	private static final int CONVERGENCE_ROUNDS = 8;

	private static final Set<String> TAXED_IPI = Set.of("00", "49", "50", "99");

	public ItemTaxation calculate(TaxDefinition definition, ItemAmounts amounts, TaxContext context) {
		ItemTaxation taxation = calculate(definition, amounts, context, Percentages.zero());
		if (!context.isPriceInclusiveOfIbsCbs() || !Boolean.FALSE.equals(context.icmsBaseIncludesIbsCbs()) || taxation.ibsCbs() == null) {
			return taxation;
		}
		for (int round = 0; round < CONVERGENCE_ROUNDS; round++) {
			taxation = calculate(definition, amounts, context, taxation.ibsCbs().regularAmount());
		}
		return taxation;
	}

	private ItemTaxation calculate(TaxDefinition definition, ItemAmounts amounts, TaxContext context, BigDecimal excludedFromIcms) {
		BigDecimal operation = amounts.operationValue();
		RatedTax ipi = ipi(definition.ipi(), operation);
		IcmsTaxation icms = icms(definition, icmsBase(operation, ipi, context).subtract(excludedFromIcms), operation.add(ipi.amount()));
		DestinationTaxation destination = destination(definition.destination(), icms, context);
		RatedTax pis = contribution(definition.pis(), operation, icms, context);
		RatedTax cofins = contribution(definition.cofins(), operation, icms, context);
		IbsCbsTaxation ibsCbs = ibsCbs(definition.ibsCbs(), ibsCbsNet(operation, icms, destination, pis, cofins), context);
		return new ItemTaxation(definition, amounts, icms, destination, ipi, pis, cofins, ibsCbs);
	}

	private BigDecimal icmsBase(BigDecimal operation, RatedTax ipi, TaxContext context) {
		if (context.finalConsumer()) {
			return operation.add(ipi.amount());
		}
		return operation;
	}

	private IcmsTaxation icms(TaxDefinition definition, BigDecimal fullBase, BigDecimal substitutionStart) {
		IcmsDefinition icms = definition.icms();
		IcmsGroup group = IcmsGroup.of(icms.code());
		RatedTax gross = ownTax(group, icms, fullBase);
		BigDecimal deferred = Percentages.of(gross.amount(), icms.deferralRate());
		RatedTax own = new RatedTax(gross.base(), gross.rate(), gross.amount().subtract(deferred));
		RatedTax povertyFund = povertyFund(icms, gross);
		RatedTax substitution = RatedTax.NONE;
		RatedTax substitutionPovertyFund = RatedTax.NONE;
		if (definition.substitution() != null) {
			substitution = substitution(definition.substitution(), fullBase, substitutionStart, own);
			substitutionPovertyFund = substitutionPovertyFund(definition.substitution(), substitution, povertyFund);
		}
		return new IcmsTaxation(group, own, gross.amount(), deferred, povertyFund, substitution, substitutionPovertyFund,
				simplesCredit(group, icms, fullBase));
	}

	private RatedTax ownTax(IcmsGroup group, IcmsDefinition icms, BigDecimal fullBase) {
		if (!group.isOwnTax() || icms.rate() == null) {
			return RatedTax.NONE;
		}
		return RatedTax.of(Percentages.reduce(fullBase, icms.baseReduction()), icms.rate());
	}

	private RatedTax povertyFund(IcmsDefinition icms, RatedTax own) {
		if (icms.povertyFundRate() == null || own.base().signum() == 0) {
			return RatedTax.NONE;
		}
		return RatedTax.of(own.base(), icms.povertyFundRate());
	}

	private RatedTax substitution(SubstitutionDefinition definition, BigDecimal ownBase, BigDecimal start, RatedTax own) {
		BigDecimal base = Percentages.reduce(Percentages.increase(start, definition.addedValueMargin()), definition.baseReduction());
		BigDecimal deduction = Optional.of(own.amount()).filter(amount -> amount.signum() > 0)
				.orElseGet(() -> Percentages.of(ownBase, definition.ownOperationRate()));
		BigDecimal amount = Percentages.of(base, definition.rate()).subtract(deduction).max(Percentages.zero());
		return new RatedTax(base, definition.rate(), amount);
	}

	private RatedTax substitutionPovertyFund(SubstitutionDefinition definition, RatedTax substitution, RatedTax ownFund) {
		if (definition.povertyFundRate() == null) {
			return RatedTax.NONE;
		}
		BigDecimal amount = Percentages.of(substitution.base(), definition.povertyFundRate()).subtract(ownFund.amount());
		return new RatedTax(substitution.base(), definition.povertyFundRate(), amount.max(Percentages.zero()));
	}

	private RatedTax simplesCredit(IcmsGroup group, IcmsDefinition icms, BigDecimal base) {
		if (!group.isCredit() || icms.simplesCreditRate() == null) {
			return RatedTax.NONE;
		}
		return RatedTax.of(base, icms.simplesCreditRate());
	}

	private DestinationTaxation destination(DestinationDefinition definition, IcmsTaxation icms, TaxContext context) {
		if (definition == null || !context.owesDestinationDifference() || icms.own().base().signum() == 0) {
			return null;
		}
		BigDecimal base = icms.own().base();
		BigDecimal interstate = Percentages.of(base, definition.interstateRate());
		if (definition.taxIncludedInBase()) {
			base = Percentages.withTaxIncluded(base.subtract(interstate), definition.internalRate().add(Percentages.orZero(definition.povertyFundRate())));
		}
		BigDecimal amount = Percentages.of(base, definition.internalRate()).subtract(destinationDeduction(definition, base, interstate));
		return new DestinationTaxation(base, definition.internalRate(), definition.interstateRate(), amount.max(Percentages.zero()),
				RatedTax.of(base, definition.povertyFundRate()));
	}

	private BigDecimal destinationDeduction(DestinationDefinition definition, BigDecimal base, BigDecimal interstate) {
		if (definition.taxIncludedInBase()) {
			return interstate;
		}
		return Percentages.of(base, definition.interstateRate());
	}

	private RatedTax ipi(IpiDefinition ipi, BigDecimal operation) {
		if (ipi == null || !TAXED_IPI.contains(ipi.cst())) {
			return RatedTax.NONE;
		}
		return RatedTax.of(operation, ipi.rate());
	}

	private RatedTax contribution(ContributionDefinition contribution, BigDecimal operation, IcmsTaxation icms, TaxContext context) {
		if (contribution == null || contribution.rate() == null || !context.hasContributions()) {
			return RatedTax.NONE;
		}
		if (Boolean.TRUE.equals(contribution.icmsExcludedFromBase())) {
			return RatedTax.of(operation.subtract(icms.own().amount()), contribution.rate());
		}
		return RatedTax.of(operation, contribution.rate());
	}

	private BigDecimal ibsCbsNet(BigDecimal operation, IcmsTaxation icms, DestinationTaxation destination, RatedTax pis, RatedTax cofins) {
		BigDecimal destinationTotal = Optional.ofNullable(destination)
				.map(value -> value.amount().add(value.povertyFund().amount()))
				.orElseGet(Percentages::zero);
		return operation.subtract(icms.own().amount()).subtract(icms.povertyFund().amount()).subtract(destinationTotal)
				.subtract(pis.amount()).subtract(cofins.amount());
	}

	private IbsCbsTaxation ibsCbs(IbsCbsDefinition definition, BigDecimal net, TaxContext context) {
		if (definition == null) {
			return null;
		}
		BigDecimal stateRate = Percentages.reduceRate(definition.ibsStateRate(), definition.ibsReduction());
		BigDecimal cityRate = Percentages.reduceRate(definition.ibsCityRate(), definition.ibsReduction());
		BigDecimal federalRate = Percentages.reduceRate(definition.cbsRate(), definition.cbsReduction());
		BigDecimal base = ibsCbsBase(net, stateRate.add(cityRate).add(federalRate), definition, context);
		return new IbsCbsTaxation(RatedTax.of(base, stateRate), RatedTax.of(base, cityRate), RatedTax.of(base, federalRate),
				RatedTax.of(base, definition.simplesIbsRate()), RatedTax.of(base, definition.simplesCbsRate()));
	}

	private BigDecimal ibsCbsBase(BigDecimal net, BigDecimal totalRate, IbsCbsDefinition definition, TaxContext context) {
		if (context.isPriceInclusiveOfIbsCbs() && definition.hasRegularTax()) {
			return Percentages.withoutTaxOnTop(net, totalRate);
		}
		return net;
	}

}
