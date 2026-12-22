package com.fiscalimplify.fiscalimplify.invoice.xml;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fiscalimplify.fiscalimplify.certificate.vo.A1Credential;
import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import com.fiscalimplify.fiscalimplify.commons.vo.Cnpj;
import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import com.fiscalimplify.fiscalimplify.company.enums.TaxRegime;
import com.fiscalimplify.fiscalimplify.invoice.config.TechnicalResponsibleProperties;
import com.fiscalimplify.fiscalimplify.invoice.service.InvoiceSigner;
import com.fiscalimplify.fiscalimplify.invoice.vo.CalculatedInvoice;
import com.fiscalimplify.fiscalimplify.invoice.vo.InvoiceLine;
import com.fiscalimplify.fiscalimplify.invoice.vo.InvoiceTotals;
import com.fiscalimplify.fiscalimplify.sefaz.xml.NfeSchemaValidator;
import com.fiscalimplify.fiscalimplify.sefaz.xml.NfeSigner;
import com.fiscalimplify.fiscalimplify.sefaz.xml.XmlSupport;
import com.fiscalimplify.fiscalimplify.support.Samples;
import com.fiscalimplify.fiscalimplify.support.SignatureCheck;
import com.fiscalimplify.fiscalimplify.support.TestCertificates;
import com.fiscalimplify.fiscalimplify.taxrule.enums.IcmsGroup;
import com.fiscalimplify.fiscalimplify.taxrule.enums.RecipientType;
import com.fiscalimplify.fiscalimplify.taxrule.service.CearaTaxPolicy;
import com.fiscalimplify.fiscalimplify.taxrule.service.TaxCalculator;
import com.fiscalimplify.fiscalimplify.taxrule.service.TaxDefinitionValidator;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ContributionDefinition;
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
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.xml.sax.SAXException;

/**
 * XML gerado conferido no XSD oficial, para cada grupo de ICMS e situação, e assinatura sob concorrência.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
class NfeXmlTests {

	private static final BigDecimal TWENTY = Samples.number("20");

	private static final SubstitutionDefinition SUBSTITUTION = new SubstitutionDefinition("4", Samples.number("40"), Samples.number("10"),
			TWENTY, Samples.number("2"), TWENTY);

	private final TaxCalculator calculator = new TaxCalculator();

	private final TaxDefinitionValidator definitionValidator = new TaxDefinitionValidator(new CearaTaxPolicy());

	private final NfeSchemaValidator schemaValidator = new NfeSchemaValidator();

	private final InvoiceSigner signer = new InvoiceSigner(new NfeXmlBuilder(new NfeItemXmlWriter(),
			new TechnicalResponsibleProperties("11222333000181", "Contato", "a@b.com", "8533334444", "01", "G8063VRTNDMO886SFNK5LDUDEI24XJ22YIPO")),
			new NfeSigner(), schemaValidator);

	NfeXmlTests() throws SAXException {
	}

	@ParameterizedTest
	@ValueSource(strings = {"00", "10", "20", "30", "40", "41", "50", "51", "60", "70", "90"})
	void grupoDeIcmsDoRegimeNormalAtendeAoLeiaute(String code) {
		assertThat(sign(TaxRegime.NORMAL, null, definition(code, Samples.ibsCbs()), LocalDate.of(2026, 12, 22))).contains("<CST>" + code + "</CST>");
	}

	@ParameterizedTest
	@ValueSource(strings = {"101", "102", "103", "201", "202", "203", "300", "400", "500", "900"})
	void grupoDeIcmsDoSimplesAtendeAoLeiaute(String code) {
		assertThat(sign(TaxRegime.SIMPLES_NACIONAL, null, definition(code, null), LocalDate.of(2026, 12, 22))).contains("<CSOSN>" + code + "</CSOSN>");
	}

	@Test
	void notaDe2027LevaTotalDoItemENaoLevaPisCofins() {
		String xml = sign(TaxRegime.NORMAL, true, definition("00", Samples.ibsCbs()), LocalDate.of(2027, 1, 15));
		assertThat(xml).contains("<vItem>100.00</vItem>", "<vNFTot>100.00</vNFTot>").doesNotContain("<PIS>", "<COFINS>");
	}

	@Test
	void simplesInformaAliquotasEfetivasSemGrupoRegular() {
		IbsCbsDefinition simples = new IbsCbsDefinition("000", "000001", null, null, null, null, null, Samples.number("0.1"), Samples.number("0.5"));
		String xml = sign(TaxRegime.SIMPLES_NACIONAL, null, definition("102", simples), LocalDate.of(2027, 1, 15));
		assertThat(xml).contains("<gTribSN>", "<vCBSSN>").doesNotContain("<gIBSCBS>");
	}

	@Test
	void reducaoDeAliquotaDoIbsECbsAtendeAoLeiaute() {
		IbsCbsDefinition reduced = new IbsCbsDefinition("200", "200032", Samples.number("0.1"), Samples.number("0"), Samples.number("0.9"),
				Samples.number("60"), Samples.number("60"), null, null);
		assertThat(sign(TaxRegime.NORMAL, null, definition("00", reduced), LocalDate.of(2026, 12, 22))).contains("<pAliqEfet>0.36</pAliqEfet>");
	}

	@Test
	void recusaXmlForaDoLeiaute() {
		assertThatThrownBy(() -> schemaValidator.requireValid("<NFe xmlns=\"http://www.portalfiscal.inf.br/nfe\"/>"))
				.isInstanceOf(DomainRuleViolationException.class);
	}

	@Test
	void assinaturasSimultaneasNuncaMisturamCertificados() throws Exception {
		A1Credential first = TestCertificates.credential("first");
		A1Credential second = TestCertificates.credential("second");
		CalculatedInvoice invoice = invoice(TaxRegime.NORMAL, null, Samples.internal(), LocalDate.of(2026, 12, 22));
		try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
			List<Callable<Boolean>> tasks = IntStream.range(0, 400).mapToObj(position -> (Callable<Boolean>) () -> {
				A1Credential own = List.of(first, second).get(position % 2);
				A1Credential other = List.of(second, first).get(position % 2);
				String xml = signer.sign(invoice, 1, position + 1, own).xml();
				return SignatureCheck.isValid(XmlSupport.parse(xml), own.certificate())
						&& !SignatureCheck.isValid(XmlSupport.parse(xml), other.certificate());
			}).toList();
			for (Future<Boolean> result : executor.invokeAll(tasks)) {
				assertThat(result.get()).isTrue();
			}
		}
	}

	private String sign(TaxRegime regime, Boolean icmsBase, TaxDefinition definition, LocalDate date) {
		String xml = signer.sign(invoice(regime, icmsBase, definition, date), 1, 1, TestCertificates.credential("first")).xml();
		assertThat(xml).doesNotContain("\n", "&#13;").contains("<hashCSRT>");
		return xml;
	}

	private CalculatedInvoice invoice(TaxRegime regime, Boolean icmsBase, TaxDefinition definition, LocalDate date) {
		Issuer issuer = new Issuer(Cnpj.of(TestCertificates.FIRST_CNPJ));
		issuer.identify("Empresa de Teste Ltda", null, "060000015", Samples.company(TestCertificates.FIRST_CNPJ, 3).address().toAddress());
		issuer.defineTaxProfile(regime, null, icmsBase);
		TaxContext context = new TaxContext(regime, null, icmsBase, BrazilianState.CE, BrazilianState.CE, RecipientType.TAXPAYER, false, date);
		definitionValidator.requireValid(definition, context);
		BigDecimal zero = Percentages.zero();
		ItemTaxation taxation = calculator.calculate(definition, new ItemAmounts(Samples.number("100.00"), zero, zero, zero, zero), context);
		List<InvoiceLine> lines = List.of(new InvoiceLine(1, Samples.item(null), taxation));
		return new CalculatedInvoice(issuer, FiscalEnvironment.HOMOLOGATION, date.atTime(10, 0).atOffset(java.time.ZoneOffset.ofHours(-3)),
				Samples.sale(), context, lines, InvoiceTotals.of(lines), List.of());
	}

	private TaxDefinition definition(String code, IbsCbsDefinition ibsCbs) {
		IcmsGroup group = IcmsGroup.of(code);
		boolean fund = Set.of("00", "10", "20", "70", "90").contains(code);
		IcmsDefinition icms = new IcmsDefinition(code, when(group.isOwnTax(), "3"), when(group.isOwnTax(), TWENTY),
				when(group.isBaseReduction(), Samples.number("30.5")), when(group.isDeferral(), Samples.number("50")), when(fund, Samples.number("2")),
				when(group.isCredit(), Samples.number("1.25")));
		return new TaxDefinition("5102", "0", when(group.isSubstitution(), "2803800"), null, when(group.isSimples(), "01"), icms,
				when(group.isSubstitution(), SUBSTITUTION), null, new IpiDefinition("53", "999", null), Samples.contribution("1.65"),
				new ContributionDefinition("99", Samples.number("0"), null), ibsCbs, "Observação legal");
	}

	private static <T> T when(boolean condition, T value) {
		return Optional.of(value).filter(candidate -> condition).orElse(null);
	}

}
