package com.fiscalimplify.fiscalimplify.taxrule.service;

import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.company.enums.TaxRegime;
import com.fiscalimplify.fiscalimplify.taxrule.enums.IcmsGroup;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ContributionDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IbsCbsDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IcmsDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IpiDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxContext;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxDefinition;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Recusa uma tributação incompleta ou incoerente antes do cálculo. Nada é completado com zero por omissão.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
@RequiredArgsConstructor
public class TaxDefinitionValidator {

	private static final String INCOMPLETE = "incomplete_tax_rule";

	private static final Set<IcmsGroup> POVERTY_FUND_GROUPS = Set.of(IcmsGroup.ICMS00, IcmsGroup.ICMS10, IcmsGroup.ICMS20, IcmsGroup.ICMS70, IcmsGroup.ICMS90);

	private static final Set<String> TAXED_IPI = Set.of("00", "49", "50", "99");

	private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

	private final CearaTaxPolicy cearaTaxPolicy;

	public void requireValid(TaxDefinition definition, TaxContext context) {
		DomainGuard.require(context.scope().accepts(definition.cfop()), "invalid_cfop",
				"O CFOP " + definition.cfop() + " não combina com operação " + context.scope().getLabel().toLowerCase(Locale.ROOT) + ".");
		DomainGuard.matches(definition.origin(), "[0-8]", "A origem da mercadoria deve estar entre 0 e 8.");
		requireIcms(definition, context);
		requireDestination(definition, context);
		requireIpi(definition.ipi());
		requireContributions(definition, context);
		requireIbsCbs(definition.ibsCbs(), context);
		cearaTaxPolicy.requireValid(definition, context);
	}

	private void requireIcms(TaxDefinition definition, TaxContext context) {
		IcmsDefinition icms = definition.icms();
		IcmsGroup group = IcmsGroup.of(icms.code());
		DomainGuard.require(group.isSimples() == context.regime().isSimplesCodes(), "icms_code_regime_mismatch",
				"O código " + icms.code() + " não é permitido para o regime " + context.regime().getLabel() + ".");
		requirePercentages(icms.rate(), icms.baseReduction(), icms.deferralRate(), icms.povertyFundRate(), icms.simplesCreditRate());
		requireOnlyExpectedFields(group, icms);
		DomainGuard.require(!group.isOwnTax() || group.isOpen() || icms.rate() != null, INCOMPLETE, "Falta a alíquota de ICMS.");
		DomainGuard.require(icms.rate() == null || StringUtils.hasText(icms.baseMode()), INCOMPLETE, "Falta a modalidade da base de ICMS.");
		DomainGuard.require(!Set.of(IcmsGroup.ICMS20, IcmsGroup.ICMS70).contains(group) || icms.baseReduction() != null, INCOMPLETE,
				"Falta o percentual de redução da base de ICMS.");
		DomainGuard.require(group != IcmsGroup.ICMS51 || icms.deferralRate() != null, INCOMPLETE, "Falta o percentual do diferimento.");
		DomainGuard.require(!group.isCredit() || group.isOpen() || icms.simplesCreditRate() != null, INCOMPLETE,
				"Falta o percentual de crédito do Simples.");
		DomainGuard.require(!group.isSubstitution() || group.isOpen() || definition.substitution() != null, INCOMPLETE,
				"Falta a substituição tributária exigida pelo código " + icms.code() + ".");
		DomainGuard.require(group.isSubstitution() || definition.substitution() == null, "unexpected_substitution",
				"O código " + icms.code() + " não admite substituição tributária.");
		DomainGuard.require(definition.substitution() == null || StringUtils.hasText(definition.cest()), INCOMPLETE,
				"Falta o CEST, obrigatório com substituição tributária.");
	}

	private void requireOnlyExpectedFields(IcmsGroup group, IcmsDefinition icms) {
		boolean coherent = (group.isOwnTax() || icms.rate() == null)
				&& (group.isBaseReduction() || icms.baseReduction() == null)
				&& (group.isDeferral() || icms.deferralRate() == null)
				&& (group.isCredit() || icms.simplesCreditRate() == null)
				&& (POVERTY_FUND_GROUPS.contains(group) || icms.povertyFundRate() == null);
		DomainGuard.require(coherent, "unexpected_icms_field",
				"O código " + icms.code() + " não aceita um dos percentuais informados (alíquota, redução, diferimento, crédito ou FECOP).");
	}

	private void requireDestination(TaxDefinition definition, TaxContext context) {
		boolean taxed = IcmsGroup.of(definition.icms().code()).isOwnTax() && definition.icms().rate() != null;
		DomainGuard.require(!context.owesDestinationDifference() || !taxed || definition.destination() != null, INCOMPLETE,
				"Falta o DIFAL: venda interestadual a consumidor final não contribuinte.");
	}

	private void requireIpi(IpiDefinition ipi) {
		if (ipi == null) {
			return;
		}
		requirePercentages(ipi.rate());
		DomainGuard.require(!TAXED_IPI.contains(ipi.cst()) || ipi.rate() != null, INCOMPLETE, "Falta a alíquota de IPI.");
	}

	private void requireContributions(TaxDefinition definition, TaxContext context) {
		if (!context.hasContributions()) {
			return;
		}
		requireContribution(definition.pis(), "PIS");
		requireContribution(definition.cofins(), "COFINS");
	}

	private void requireContribution(ContributionDefinition contribution, String label) {
		DomainGuard.require(contribution != null, INCOMPLETE, "Falta a tributação de " + label + ".");
		requirePercentages(contribution.rate());
		DomainGuard.require(contribution.cst().matches("0[1246789]|[4-9]\\d"), "unsupported_contribution_code",
				"CST de " + label + " não suportado: " + contribution.cst() + ".");
		boolean rated = contribution.cst().matches("0[12]|[4-9]\\d");
		DomainGuard.require(rated == (contribution.rate() != null), INCOMPLETE,
				"CST " + contribution.cst() + " de " + label + ": informe a alíquota nos CST 01, 02 e 49 a 99, e não informe nos demais.");
		DomainGuard.require(!rated || contribution.rate().signum() == 0 || contribution.icmsExcludedFromBase() != null, INCOMPLETE,
				"Falta decidir se o ICMS sai da base de " + label + ".");
	}

	private void requireIbsCbs(IbsCbsDefinition ibsCbs, TaxContext context) {
		DomainGuard.require(context.regime() != TaxRegime.MEI || ibsCbs == null, "unexpected_ibs_cbs", "O MEI não informa IBS nem CBS.");
		DomainGuard.require(context.regime() != TaxRegime.NORMAL || ibsCbs != null, INCOMPLETE,
				"Falta a tributação de IBS e CBS, obrigatória no regime normal.");
		if (ibsCbs == null) {
			return;
		}
		requirePercentages(ibsCbs.ibsStateRate(), ibsCbs.ibsCityRate(), ibsCbs.cbsRate(), ibsCbs.ibsReduction(), ibsCbs.cbsReduction(),
				ibsCbs.simplesIbsRate(), ibsCbs.simplesCbsRate());
		DomainGuard.require(!ibsCbs.hasRegularTax() || ibsCbs.ibsCityRate() != null && ibsCbs.cbsRate() != null, INCOMPLETE,
				"Faltam alíquotas de IBS municipal ou CBS.");
		DomainGuard.require(!ibsCbs.hasRegularTax() || !context.isPriceInclusiveOfIbsCbs() || context.icmsBaseIncludesIbsCbs() != null,
				"icms_base_decision_required",
				"A partir de 2027 é preciso definir, no cadastro da empresa, se IBS e CBS compõem a base do ICMS.");
		boolean simplesWithoutRegularRegime = context.regime() == TaxRegime.SIMPLES_NACIONAL && context.ibsCbsRegimeCode() == null;
		DomainGuard.require(!simplesWithoutRegularRegime || !ibsCbs.hasRegularTax(), "unexpected_ibs_cbs",
				"Simples Nacional sem opção pelo regime regular informa apenas as alíquotas efetivas do Simples.");
	}

	private void requirePercentages(BigDecimal... values) {
		boolean valid = Arrays.stream(values).filter(Objects::nonNull)
				.allMatch(value -> value.signum() >= 0 && value.compareTo(HUNDRED) <= 0 && value.stripTrailingZeros().scale() <= 4);
		DomainGuard.require(valid, "invalid_percentage", "Percentuais devem estar entre 0 e 100, com até 4 casas.");
	}

}
