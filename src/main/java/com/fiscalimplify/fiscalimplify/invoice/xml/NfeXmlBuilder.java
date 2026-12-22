package com.fiscalimplify.fiscalimplify.invoice.xml;

import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.commons.vo.AccessKey;
import com.fiscalimplify.fiscalimplify.commons.vo.Cnpj;
import com.fiscalimplify.fiscalimplify.commons.vo.Cpf;
import com.fiscalimplify.fiscalimplify.commons.vo.StateRegistration;
import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import com.fiscalimplify.fiscalimplify.company.vo.IssuerAddress;
import com.fiscalimplify.fiscalimplify.invoice.config.TechnicalResponsibleProperties;
import com.fiscalimplify.fiscalimplify.invoice.dto.CarrierRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.ElectronicPaymentRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.FreightRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.IntermediaryRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.PaymentRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.RecipientRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.VolumeRequest;
import com.fiscalimplify.fiscalimplify.invoice.enums.PaymentMethod;
import com.fiscalimplify.fiscalimplify.invoice.service.InvoiceCalculator;
import com.fiscalimplify.fiscalimplify.invoice.vo.CalculatedInvoice;
import com.fiscalimplify.fiscalimplify.invoice.vo.InvoiceTotals;
import com.fiscalimplify.fiscalimplify.sefaz.xml.XmlSupport;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IbsCbsDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.Percentages;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.w3c.dom.Document;

/**
 * Monta o XML da NF-e 4.00 a partir da nota calculada. Não calcula nada: só escreve.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
@RequiredArgsConstructor
public class NfeXmlBuilder {

	public static final String MODEL = "55";

	private static final String VERSION = "4.00";

	private static final String NORMAL_EMISSION = "1";

	private static final String HOMOLOGATION_NAME = "NF-E EMITIDA EM AMBIENTE DE HOMOLOGACAO - SEM VALOR FISCAL";

	private static final String BRAZIL_CODE = "1058";

	private final NfeItemXmlWriter itemWriter;

	private final TechnicalResponsibleProperties technicalResponsible;

	public AccessKey newAccessKey(CalculatedInvoice invoice, int series, long number) {
		return AccessKey.generate(invoice.issuer().getState(), invoice.issuedAt(), Cnpj.of(invoice.issuer().getCnpj()), MODEL, series,
				number, NORMAL_EMISSION);
	}

	public Document build(CalculatedInvoice invoice, AccessKey accessKey, int series, long number) {
		Document document = XmlSupport.newDocument();
		XmlNode information = XmlNode.root(document, "NFe").child("infNFe")
				.attribute("versao", VERSION)
				.attribute("Id", "NFe" + accessKey.value());
		writeIdentification(information.child("ide"), invoice, accessKey, series, number);
		writeIssuer(information.child("emit"), invoice.issuer());
		writeRecipient(information.child("dest"), invoice);
		invoice.lines().forEach(line -> itemWriter.write(information.child("det"), line, invoice.context()));
		writeTotals(information.child("total"), invoice);
		writeTransport(information.child("transp"), invoice.request().freight());
		writePayments(information.child("pag"), invoice.request());
		writeIntermediary(information, invoice.request().intermediary());
		writeAdditionalInformation(information, invoice);
		writeTechnicalResponsible(information, accessKey);
		return document;
	}

	private void writeIdentification(XmlNode ide, CalculatedInvoice invoice, AccessKey accessKey, int series, long number) {
		InvoiceRequest request = invoice.request();
		ide.text("cUF", invoice.issuer().getState().getIbgeCode())
				.text("cNF", accessKey.numericCode())
				.text("natOp", request.operationNature())
				.text("mod", MODEL)
				.text("serie", String.valueOf(series))
				.text("nNF", String.valueOf(number))
				.text("dhEmi", invoice.issuedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssxxx")))
				.text("tpNF", flag(InvoiceCalculator.isOutbound(invoice.lines().getFirst().taxation().definition().cfop())))
				.text("idDest", invoice.context().scope().getCode())
				.text("cMunFG", invoice.issuer().getCityCode())
				.text("tpImp", "1")
				.text("tpEmis", NORMAL_EMISSION)
				.text("cDV", accessKey.verifier())
				.text("tpAmb", invoice.environment().getCode())
				.text("finNFe", request.purpose().getCode())
				.text("indFinal", flag(request.finalConsumer()))
				.text("indPres", request.presence().getCode());
		if (request.presence().isIntermediaryRequired()) {
			ide.text("indIntermed", flag(request.intermediary() != null));
		}
		ide.text("procEmi", "0").text("verProc", "fiscalsimplify 1.0");
		request.referencedAccessKeys().forEach(key -> ide.child("NFref").text("refNFe", key));
	}

	private void writeIssuer(XmlNode emit, Issuer issuer) {
		emit.text("CNPJ", issuer.getCnpj()).text("xNome", issuer.getLegalName()).text("xFant", issuer.getTradeName());
		emit.child("enderEmit")
				.text("xLgr", issuer.getStreet())
				.text("nro", issuer.getStreetNumber())
				.text("xCpl", issuer.getComplement())
				.text("xBairro", issuer.getDistrict())
				.text("cMun", issuer.getCityCode())
				.text("xMun", issuer.getCityName())
				.text("UF", issuer.getState().name())
				.text("CEP", issuer.getZipCode())
				.text("cPais", BRAZIL_CODE)
				.text("xPais", "BRASIL")
				.text("fone", issuer.getPhone());
		emit.text("IE", issuer.getStateRegistration())
				.text("CRT", String.valueOf(issuer.getTaxRegime().getCode()))
				.text("tpRegimeIBSCBS", issuer.getIbsCbsRegimeCode());
	}

	private void writeRecipient(XmlNode dest, CalculatedInvoice invoice) {
		RecipientRequest recipient = invoice.request().recipient();
		IssuerAddress address = recipient.address().toAddress();
		writeDocument(dest, recipient.document());
		dest.text("xNome", recipientName(recipient, invoice.environment()));
		dest.child("enderDest")
				.text("xLgr", address.street())
				.text("nro", address.number())
				.text("xCpl", address.complement())
				.text("xBairro", address.district())
				.text("cMun", address.cityCode())
				.text("xMun", address.cityName())
				.text("UF", address.state().name())
				.text("CEP", address.zipCode())
				.text("cPais", BRAZIL_CODE)
				.text("xPais", "BRASIL")
				.text("fone", address.phone());
		dest.text("indIEDest", recipient.stateRegistrationIndicator().getCode());
		if (StringUtils.hasText(recipient.stateRegistration())) {
			dest.text("IE", StateRegistration.of(recipient.stateRegistration(), address.state()).value());
		}
		dest.text("email", recipient.email());
	}

	private String recipientName(RecipientRequest recipient, FiscalEnvironment environment) {
		if (environment.isHomologation()) {
			return HOMOLOGATION_NAME;
		}
		return recipient.name();
	}

	private void writeTotals(XmlNode total, CalculatedInvoice invoice) {
		InvoiceTotals totals = invoice.totals();
		XmlNode icms = total.child("ICMSTot")
				.money("vBC", totals.icmsBase())
				.money("vICMS", totals.icms())
				.money("vICMSDeson", Percentages.zero());
		if (invoice.lines().stream().anyMatch(line -> line.taxation().destination() != null)) {
			icms.money("vFCPUFDest", totals.destinationPovertyFund())
					.money("vICMSUFDest", totals.destinationIcms())
					.money("vICMSUFRemet", Percentages.zero());
		}
		icms.money("vFCP", totals.povertyFund())
				.money("vBCST", totals.substitutionBase())
				.money("vST", totals.substitution())
				.money("vFCPST", totals.substitutionPovertyFund())
				.money("vFCPSTRet", Percentages.zero())
				.money("vProd", totals.products())
				.money("vFrete", totals.freight())
				.money("vSeg", totals.insurance())
				.money("vDesc", totals.discount())
				.money("vII", Percentages.zero())
				.money("vIPI", totals.ipi())
				.money("vIPIDevol", Percentages.zero())
				.money("vPIS", totals.pis())
				.money("vCOFINS", totals.cofins())
				.money("vOutro", totals.other())
				.money("vNF", totals.total());
		writeIbsCbsTotals(total, invoice);
		if (invoice.context().isPriceInclusiveOfIbsCbs()) {
			total.money("vNFTot", totals.total());
		}
	}

	private void writeIbsCbsTotals(XmlNode total, CalculatedInvoice invoice) {
		List<IbsCbsDefinition> definitions = invoice.lines().stream().map(line -> line.taxation().definition().ibsCbs())
				.filter(Objects::nonNull).toList();
		boolean regular = definitions.stream().anyMatch(IbsCbsDefinition::hasRegularTax);
		boolean simples = definitions.stream().anyMatch(IbsCbsDefinition::hasSimplesTax);
		if (!regular && !simples) {
			return;
		}
		XmlNode group = total.child("IBSCBSTot");
		if (regular) {
			writeRegularTotals(group, invoice.totals());
		}
		if (simples) {
			group.child("gTribSN").money("vIBSSN", invoice.totals().simplesIbs()).money("vCBSSN", invoice.totals().simplesCbs());
		}
	}

	private void writeRegularTotals(XmlNode group, InvoiceTotals totals) {
		BigDecimal zero = Percentages.zero();
		group.money("vBCIBSCBS", totals.ibsCbsBase());
		XmlNode ibs = group.child("gIBS");
		ibs.child("gIBSUF").money("vDif", zero).money("vDevTrib", zero).money("vIBSUF", totals.ibsState());
		ibs.child("gIBSMun").money("vDif", zero).money("vDevTrib", zero).money("vIBSMun", totals.ibsCity());
		ibs.money("vIBS", totals.ibsState().add(totals.ibsCity())).money("vCredPres", zero).money("vCredPresCondSus", zero);
		group.child("gCBS").money("vDif", zero).money("vDevTrib", zero).money("vCBS", totals.cbs()).money("vCredPres", zero)
				.money("vCredPresCondSus", zero);
	}

	private void writeTransport(XmlNode transport, FreightRequest freight) {
		transport.text("modFrete", freight.mode().getCode());
		if (freight.carrier() != null) {
			CarrierRequest carrier = freight.carrier();
			XmlNode group = transport.child("transporta");
			writeDocument(group, carrier.document());
			group.text("xNome", carrier.name()).text("IE", carrier.stateRegistration()).text("xEnder", carrier.address())
					.text("xMun", carrier.cityName()).text("UF", carrier.state());
		}
		if (freight.volume() != null) {
			VolumeRequest volume = freight.volume();
			XmlNode group = transport.child("vol");
			group.text("qVol", Optional.ofNullable(volume.quantity()).map(String::valueOf).orElse(null)).text("esp", volume.species())
					.text("pesoL", weight(volume.netWeight())).text("pesoB", weight(volume.grossWeight()));
		}
	}

	private void writePayments(XmlNode payment, InvoiceRequest request) {
		if (!request.purpose().hasPayment()) {
			payment.child("detPag").text("tPag", PaymentMethod.NONE.getCode()).money("vPag", Percentages.zero());
			return;
		}
		request.payments().forEach(detail -> writePayment(payment.child("detPag"), detail));
		payment.moneyIfPositive("vTroco", Percentages.orZero(request.change()));
	}

	private void writePayment(XmlNode detail, PaymentRequest payment) {
		detail.text("indPag", Optional.ofNullable(payment.installment()).map(NfeXmlBuilder::flag).orElse(null))
				.text("tPag", payment.method().getCode())
				.text("xPag", Optional.ofNullable(payment.description()).filter(text -> payment.method() == PaymentMethod.OTHER).orElse(null))
				.money("vPag", payment.amount());
		if (!payment.method().isElectronic()) {
			return;
		}
		XmlNode card = detail.child("card");
		if (payment.electronic() == null) {
			card.text("tpIntegra", "2");
			return;
		}
		ElectronicPaymentRequest electronic = payment.electronic();
		card.text("tpIntegra", integrationCode(electronic))
				.text("CNPJ", Optional.ofNullable(electronic.institutionCnpj()).filter(StringUtils::hasText).map(cnpj -> Cnpj.of(cnpj).value()).orElse(null))
				.text("tBand", electronic.brandCode())
				.text("cAut", electronic.authorization());
	}

	private String integrationCode(ElectronicPaymentRequest electronic) {
		if (electronic.integrated()) {
			return "1";
		}
		return "2";
	}

	private void writeIntermediary(XmlNode information, IntermediaryRequest intermediary) {
		if (intermediary != null) {
			information.child("infIntermed").text("CNPJ", Cnpj.of(intermediary.cnpj()).value()).text("idCadIntTran", intermediary.sellerId());
		}
	}

	private void writeAdditionalInformation(XmlNode information, CalculatedInvoice invoice) {
		String text = Stream.concat(Stream.ofNullable(invoice.request().additionalInfo()),
						invoice.lines().stream().map(line -> line.taxation().definition().legalNote()))
				.filter(StringUtils::hasText)
				.map(String::trim)
				.distinct()
				.collect(Collectors.joining(" | "));
		if (StringUtils.hasText(text)) {
			information.child("infAdic").text("infCpl", text);
		}
	}

	private void writeTechnicalResponsible(XmlNode information, AccessKey accessKey) {
		if (!technicalResponsible.isConfigured()) {
			return;
		}
		XmlNode group = information.child("infRespTec")
				.text("CNPJ", Cnpj.of(technicalResponsible.cnpj()).value())
				.text("xContato", technicalResponsible.contact())
				.text("email", technicalResponsible.email())
				.text("fone", technicalResponsible.phone());
		if (technicalResponsible.hasCsrt()) {
			group.text("idCSRT", technicalResponsible.csrtId()).text("hashCSRT", technicalResponsible.csrtHash(accessKey));
		}
	}

	private void writeDocument(XmlNode node, String document) {
		String value = document.toUpperCase(Locale.ROOT).replaceAll("[./\\s-]", "");
		if (value.length() == 11) {
			node.text("CPF", Cpf.of(value).value());
			return;
		}
		node.text("CNPJ", Cnpj.of(value).value());
	}

	private String weight(BigDecimal value) {
		return Optional.ofNullable(value).map(weight -> weight.setScale(3, RoundingMode.UNNECESSARY).toPlainString()).orElse(null);
	}

	private static String flag(boolean value) {
		if (value) {
			return "1";
		}
		return "0";
	}

}
