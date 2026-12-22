package com.fiscalimplify.fiscalimplify.taxrule.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import com.fiscalimplify.fiscalimplify.company.enums.TaxRegime;
import com.fiscalimplify.fiscalimplify.support.Samples;
import com.fiscalimplify.fiscalimplify.taxrule.enums.RecipientType;
import com.fiscalimplify.fiscalimplify.taxrule.vo.DestinationDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IbsCbsDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IcmsDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IpiDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ItemAmounts;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ItemTaxation;
import com.fiscalimplify.fiscalimplify.taxrule.vo.Percentages;
import com.fiscalimplify.fiscalimplify.taxrule.vo.SubstitutionDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxContext;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxDefinition;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Cálculo dos tributos com valores conferidos à mão, sob as regras do Ceará.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
class TaxCalculatorTests {

	private static final LocalDate IN_2026 = LocalDate.of(2026, 12, 22);

	private static final LocalDate IN_2027 = LocalDate.of(2027, 1, 15);

	private final TaxCalculator calculator = new TaxCalculator();

	private final CearaTaxPolicy policy = new CearaTaxPolicy();

	private final TaxDefinitionValidator validator = new TaxDefinitionValidator(policy);

	@Test
	void vendaInternaNoCearaTributadaA20PorCento() {
		ItemTaxation tax = calculate(Samples.internal(), context(BrazilianState.CE, RecipientType.TAXPAYER, false, IN_2026));
		assertThat(tax.icms().own().amount()).isEqualByComparingTo("20.00");
		assertThat(tax.pis().base()).isEqualByComparingTo("80.00");
		assertThat(tax.pis().amount()).isEqualByComparingTo("1.32");
		assertThat(tax.cofins().amount()).isEqualByComparingTo("6.08");
		assertThat(tax.ibsCbs().base()).isEqualByComparingTo("72.60");
		assertThat(tax.ibsCbs().ibsAmount()).isEqualByComparingTo("0.07");
		assertThat(tax.ibsCbs().cbs().amount()).isEqualByComparingTo("0.65");
		assertThat(tax.total()).isEqualByComparingTo("100.00");
	}

	@Test
	void vendaInterestadualAConsumidorCalculaDifalComBaseUnica() {
		ItemTaxation tax = calculate(interstate(false), context(BrazilianState.SP, RecipientType.NON_TAXPAYER, true, IN_2026));
		assertThat(tax.icms().own().amount()).isEqualByComparingTo("12.00");
		assertThat(tax.destination().base()).isEqualByComparingTo("100.00");
		assertThat(tax.destination().amount()).isEqualByComparingTo("6.00");
		assertThat(tax.destination().povertyFund().amount()).isEqualByComparingTo("2.00");
	}

	@Test
	void difalComImpostoPorDentroUsaAliquotaDoDestino() {
		ItemTaxation tax = calculate(interstate(true), context(BrazilianState.SP, RecipientType.NON_TAXPAYER, true, IN_2026));
		assertThat(tax.destination().base()).isEqualByComparingTo("110.00");
		assertThat(tax.destination().amount()).isEqualByComparingTo("7.80");
		assertThat(tax.destination().povertyFund().amount()).isEqualByComparingTo("2.20");
	}

	@Test
	void substituicaoTributariaDescontaOImpostoProprio() {
		TaxDefinition definition = withSubstitution("10", Samples.number("20"));
		ItemTaxation tax = calculate(definition, context(BrazilianState.CE, RecipientType.TAXPAYER, false, IN_2026));
		assertThat(tax.icms().substitution().base()).isEqualByComparingTo("140.00");
		assertThat(tax.icms().substitution().amount()).isEqualByComparingTo("8.00");
		assertThat(tax.total()).isEqualByComparingTo("108.00");
	}

	@Test
	void ipiEntraNaBaseDoIcmsSoParaConsumidorFinal() {
		TaxDefinition source = Samples.internal();
		TaxDefinition definition = new TaxDefinition(source.cfop(), "0", null, null, null, source.icms(), null, null,
				new IpiDefinition("50", "999", Samples.number("10")), source.pis(), source.cofins(), source.ibsCbs(), null);
		assertThat(calculate(definition, context(BrazilianState.CE, RecipientType.TAXPAYER, false, IN_2026)).icms().own().base()).isEqualByComparingTo("100.00");
		ItemTaxation consumer = calculate(definition, context(BrazilianState.CE, RecipientType.NON_TAXPAYER, true, IN_2026));
		assertThat(consumer.icms().own().base()).isEqualByComparingTo("110.00");
		assertThat(consumer.total()).isEqualByComparingTo("110.00");
	}

	@Test
	void em2027PisECofinsSaemEIbsCbsFicamPorForaDaPropriaBase() {
		TaxContext context = new TaxContext(TaxRegime.NORMAL, null, true, BrazilianState.CE, BrazilianState.CE, RecipientType.TAXPAYER, false, IN_2027);
		IbsCbsDefinition ibsCbs = new IbsCbsDefinition("000", "000001", Samples.number("0.05"), Samples.number("0.05"), Samples.number("9.9"), null, null, null, null);
		ItemTaxation tax = calculate(with(ibsCbs), context);
		assertThat(tax.pis().amount()).isZero();
		assertThat(tax.icms().own().amount()).isEqualByComparingTo("20.00");
		assertThat(tax.ibsCbs().base()).isEqualByComparingTo("72.73");
		assertThat(tax.ibsCbs().base().add(tax.ibsCbs().regularAmount())).isEqualByComparingTo("80.01");
	}

	@Test
	void em2027ComIbsCbsForaDaBaseDoIcmsOCalculoConverge() {
		TaxContext context = new TaxContext(TaxRegime.NORMAL, null, false, BrazilianState.CE, BrazilianState.CE, RecipientType.TAXPAYER, false, IN_2027);
		IbsCbsDefinition ibsCbs = new IbsCbsDefinition("000", "000001", Samples.number("0.05"), Samples.number("0.05"), Samples.number("9.9"), null, null, null, null);
		ItemTaxation tax = calculate(with(ibsCbs), context);
		assertThat(tax.icms().own().base().add(tax.ibsCbs().regularAmount())).isEqualByComparingTo("100.00");
	}

	@Test
	void em2027ExigeDecisaoSobreIbsCbsNaBaseDoIcms() {
		TaxContext context = context(BrazilianState.CE, RecipientType.TAXPAYER, false, IN_2027);
		assertThatThrownBy(() -> validator.requireValid(Samples.internal(), context)).hasMessageContaining("compõem a base do ICMS");
	}

	@Test
	void recusaAliquotaInterestadualDiferenteDaLegislacaoDoCeara() {
		TaxDefinition definition = Samples.normal("6102", new IcmsDefinition("00", "3", Samples.number("7"), null, null, null, null));
		assertThatThrownBy(() -> validator.requireValid(definition, context(BrazilianState.SP, RecipientType.TAXPAYER, false, IN_2026)))
				.hasMessageContaining("12%");
	}

	@Test
	void avisaQuandoAliquotaInternaNaoEstaNaLeiDoCeara() {
		TaxDefinition definition = Samples.normal("5102", new IcmsDefinition("00", "3", Samples.number("18"), null, null, null, null));
		TaxContext context = context(BrazilianState.CE, RecipientType.TAXPAYER, false, IN_2026);
		validator.requireValid(definition, context);
		assertThat(policy.review(definition, context)).hasSize(1);
		assertThat(policy.review(Samples.internal(), context)).isEmpty();
	}

	@Test
	void nuncaCompletaTributacaoAusenteComZero() {
		TaxContext context = context(BrazilianState.CE, RecipientType.TAXPAYER, false, IN_2026);
		TaxDefinition withoutRate = Samples.normal("5102", new IcmsDefinition("00", "3", null, null, null, null, null));
		TaxDefinition source = Samples.internal();
		TaxDefinition withoutPis = new TaxDefinition("5102", "0", null, null, null, source.icms(), null, null, null, null, source.cofins(), source.ibsCbs(), null);
		assertThatThrownBy(() -> validator.requireValid(withoutRate, context)).hasMessageContaining("alíquota de ICMS");
		assertThatThrownBy(() -> validator.requireValid(withoutPis, context)).hasMessageContaining("PIS");
		assertThatThrownBy(() -> validator.requireValid(with(null), context)).hasMessageContaining("IBS e CBS");
		assertThatThrownBy(() -> validator.requireValid(Samples.normal("6102", new IcmsDefinition("00", "3", Samples.number("12"), null, null, null, null)),
				context(BrazilianState.SP, RecipientType.NON_TAXPAYER, true, IN_2026))).hasMessageContaining("DIFAL");
	}

	@ParameterizedTest
	@ValueSource(strings = {"02", "15", "53", "61"})
	void recusaIcmsMonofasico(String code) {
		TaxDefinition definition = Samples.normal("5102", new IcmsDefinition(code, null, null, null, null, null, null));
		assertThatThrownBy(() -> validator.requireValid(definition, context(BrazilianState.CE, RecipientType.TAXPAYER, false, IN_2026)))
				.isInstanceOf(DomainRuleViolationException.class);
	}

	private ItemTaxation calculate(TaxDefinition definition, TaxContext context) {
		validator.requireValid(definition, context);
		BigDecimal zero = Percentages.zero();
		return calculator.calculate(definition, new ItemAmounts(Samples.number("100.00"), zero, zero, zero, zero), context);
	}

	private TaxContext context(BrazilianState destination, RecipientType recipient, boolean finalConsumer, LocalDate date) {
		return new TaxContext(TaxRegime.NORMAL, null, null, BrazilianState.CE, destination, recipient, finalConsumer, date);
	}

	private TaxDefinition with(IbsCbsDefinition ibsCbs) {
		TaxDefinition source = Samples.internal();
		return new TaxDefinition("5102", "0", null, null, null, source.icms(), null, null, null, source.pis(), source.cofins(), ibsCbs, null);
	}

	private TaxDefinition withSubstitution(String code, BigDecimal rate) {
		TaxDefinition source = Samples.internal();
		return new TaxDefinition("5401", "0", "2803800", null, null, new IcmsDefinition(code, "3", rate, null, null, null, null),
				new SubstitutionDefinition("4", Samples.number("40"), null, Samples.number("20"), null, Samples.number("20")), null, null,
				source.pis(), source.cofins(), source.ibsCbs(), null);
	}

	private TaxDefinition interstate(boolean taxIncluded) {
		TaxDefinition source = Samples.internal();
		return new TaxDefinition("6108", "0", null, null, null, new IcmsDefinition("00", "3", Samples.number("12"), null, null, null, null), null,
				new DestinationDefinition(Samples.number("18"), Samples.number("12"), Samples.number("2"), taxIncluded), null, source.pis(),
				source.cofins(), source.ibsCbs(), null);
	}

}
