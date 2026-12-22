package com.fiscalimplify.fiscalimplify.invoice.xml;

import com.fiscalimplify.fiscalimplify.invoice.dto.ItemReferenceRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.ItemRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.TaxableUnitRequest;
import com.fiscalimplify.fiscalimplify.invoice.service.InvoiceRequestValidator;
import com.fiscalimplify.fiscalimplify.invoice.vo.InvoiceLine;
import com.fiscalimplify.fiscalimplify.taxrule.enums.IcmsGroup;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ContributionDefinition;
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
import org.springframework.util.StringUtils;

/**
 * Escreve o grupo det: produto, tributos e referência de um item.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
public class NfeItemXmlWriter {

	private static final Set<String> TAXED_IPI = Set.of("00", "49", "50", "99");

	private static final Set<String> RATED_CONTRIBUTIONS = Set.of("01", "02");

	public void write(XmlNode detail, InvoiceLine line, TaxContext context) {
		detail.attribute("nItem", String.valueOf(line.number()));
		ItemTaxation taxation = line.taxation();
		writeProduct(detail.child("prod"), line.request(), taxation);
		XmlNode tax = detail.child("imposto");
		writeIcms(tax.child("ICMS").child(taxation.icms().group().name()), taxation);
		writeIpi(tax, taxation);
		if (context.hasContributions()) {
			writeContribution(tax, "PIS", taxation.definition().pis(), taxation.pis());
			writeContribution(tax, "COFINS", taxation.definition().cofins(), taxation.cofins());
		}
		writeDestination(tax, taxation.destination());
		writeIbsCbs(tax, taxation);
		if (context.isPriceInclusiveOfIbsCbs()) {
			detail.money("vItem", taxation.total());
		}
		writeReference(detail, line.request().reference());
	}

	private void writeProduct(XmlNode product, ItemRequest item, ItemTaxation taxation) {
		TaxDefinition definition = taxation.definition();
		ItemAmounts amounts = taxation.amounts();
		TaxableUnitRequest taxable = Optional.ofNullable(item.taxableUnit())
				.orElseGet(() -> new TaxableUnitRequest(item.unit(), item.quantity(), item.unitPrice(), item.gtin()));
		product.text("cProd", item.productCode())
				.text("cEAN", gtin(item.gtin()))
				.text("xProd", item.description())
				.text("NCM", item.ncm())
				.text("CEST", definition.cest())
				.text("cBenef", definition.benefitCode())
				.text("CFOP", definition.cfop())
				.text("uCom", item.unit())
				.decimal("qCom", item.quantity())
				.decimal("vUnCom", item.unitPrice())
				.money("vProd", amounts.gross())
				.text("cEANTrib", gtin(taxable.gtin()))
				.text("uTrib", taxable.unit())
				.decimal("qTrib", taxable.quantity())
				.decimal("vUnTrib", taxable.unitPrice())
				.moneyIfPositive("vFrete", amounts.freight())
				.moneyIfPositive("vSeg", amounts.insurance())
				.moneyIfPositive("vDesc", amounts.discount())
				.moneyIfPositive("vOutro", amounts.other())
				.text("indTot", "1")
				.text("cAtivSN", definition.simplesActivityCode());
	}

	private void writeIcms(XmlNode node, ItemTaxation taxation) {
		IcmsTaxation icms = taxation.icms();
		IcmsGroup group = icms.group();
		IcmsDefinition definition = taxation.definition().icms();
		node.text("orig", taxation.definition().origin()).text(codeName(group), definition.code());
		if (group.isOwnTax() && definition.rate() != null) {
			writeOwnTax(node, icms, definition);
		}
		if (taxation.definition().substitution() != null) {
			writeSubstitution(node, icms, taxation.definition().substitution());
		}
		if (group.isCredit() && definition.simplesCreditRate() != null) {
			node.rate("pCredSN", icms.simplesCredit().rate()).money("vCredICMSSN", icms.simplesCredit().amount());
		}
	}

	private void writeOwnTax(XmlNode node, IcmsTaxation icms, IcmsDefinition definition) {
		RatedTax own = icms.own();
		node.text("modBC", definition.baseMode());
		if (icms.group().isOpen()) {
			node.money("vBC", own.base()).rateIfPositive("pRedBC", definition.baseReduction());
		}
		if (!icms.group().isOpen()) {
			writeReducedBase(node, icms, definition);
		}
		node.rate("pICMS", own.rate());
		if (icms.group() == IcmsGroup.ICMS51) {
			node.money("vICMSOp", icms.operationAmount()).rate("pDif", definition.deferralRate()).money("vICMSDif", icms.deferredAmount());
		}
		node.money("vICMS", own.amount());
		if (definition.povertyFundRate() == null || icms.povertyFund().rate().signum() == 0) {
			return;
		}
		if (icms.group() != IcmsGroup.ICMS00) {
			node.money("vBCFCP", icms.povertyFund().base());
		}
		node.rate("pFCP", icms.povertyFund().rate()).money("vFCP", icms.povertyFund().amount());
	}

	private void writeReducedBase(XmlNode node, IcmsTaxation icms, IcmsDefinition definition) {
		if (icms.group().isBaseReduction() && definition.baseReduction() != null) {
			node.rate("pRedBC", definition.baseReduction());
		}
		node.money("vBC", icms.own().base());
	}

	private void writeSubstitution(XmlNode node, IcmsTaxation icms, SubstitutionDefinition definition) {
		node.text("modBCST", definition.baseMode())
				.rateIfPositive("pMVAST", definition.addedValueMargin())
				.rateIfPositive("pRedBCST", definition.baseReduction())
				.money("vBCST", icms.substitution().base())
				.rate("pICMSST", icms.substitution().rate())
				.money("vICMSST", icms.substitution().amount());
		if (icms.substitutionPovertyFund().rate().signum() > 0) {
			node.money("vBCFCPST", icms.substitutionPovertyFund().base())
					.rate("pFCPST", icms.substitutionPovertyFund().rate())
					.money("vFCPST", icms.substitutionPovertyFund().amount());
		}
	}

	private void writeIpi(XmlNode tax, ItemTaxation taxation) {
		IpiDefinition definition = taxation.definition().ipi();
		if (definition == null) {
			return;
		}
		XmlNode ipi = tax.child("IPI").text("cEnq", definition.framework());
		if (!TAXED_IPI.contains(definition.cst())) {
			ipi.child("IPINT").text("CST", definition.cst());
			return;
		}
		ipi.child("IPITrib").text("CST", definition.cst()).money("vBC", taxation.ipi().base()).rate("pIPI", taxation.ipi().rate())
				.money("vIPI", taxation.ipi().amount());
	}

	private void writeContribution(XmlNode tax, String name, ContributionDefinition definition, RatedTax amount) {
		XmlNode group = tax.child(name).child(name + contributionGroup(definition.cst())).text("CST", definition.cst());
		if (contributionGroup(definition.cst()).equals("NT")) {
			return;
		}
		group.money("vBC", amount.base()).rate("p" + name, amount.rate()).money("v" + name, amount.amount());
	}

	private String contributionGroup(String cst) {
		if (RATED_CONTRIBUTIONS.contains(cst)) {
			return "Aliq";
		}
		if (cst.startsWith("0")) {
			return "NT";
		}
		return "Outr";
	}

	private void writeDestination(XmlNode tax, DestinationTaxation destination) {
		if (destination == null) {
			return;
		}
		tax.child("ICMSUFDest")
				.money("vBCUFDest", destination.base())
				.money("vBCFCPUFDest", destination.povertyFund().base())
				.rate("pFCPUFDest", destination.povertyFund().rate())
				.rate("pICMSUFDest", destination.internalRate())
				.rate("pICMSInter", destination.interstateRate())
				.text("pICMSInterPart", "100.00")
				.money("vFCPUFDest", destination.povertyFund().amount())
				.money("vICMSUFDest", destination.amount())
				.money("vICMSUFRemet", Percentages.zero());
	}

	private void writeIbsCbs(XmlNode tax, ItemTaxation taxation) {
		IbsCbsDefinition definition = taxation.definition().ibsCbs();
		if (definition == null) {
			return;
		}
		IbsCbsTaxation amounts = taxation.ibsCbs();
		XmlNode group = tax.child("IBSCBS").text("CST", definition.cst()).text("cClassTrib", definition.classification());
		if (definition.hasRegularTax()) {
			writeRegularTax(group.child("gIBSCBS"), definition, amounts);
		}
		if (definition.hasSimplesTax()) {
			writeSimplesTax(group.child("gTribSN"), definition, amounts);
		}
	}

	private void writeRegularTax(XmlNode group, IbsCbsDefinition definition, IbsCbsTaxation amounts) {
		group.money("vBC", amounts.base());
		XmlNode state = group.child("gIBSUF").rate("pIBSUF", definition.ibsStateRate());
		writeReduction(state, definition.ibsReduction(), amounts.ibsState());
		state.money("vIBSUF", amounts.ibsState().amount());
		XmlNode city = group.child("gIBSMun").rate("pIBSMun", definition.ibsCityRate());
		writeReduction(city, definition.ibsReduction(), amounts.ibsCity());
		city.money("vIBSMun", amounts.ibsCity().amount());
		group.money("vIBS", amounts.ibsAmount());
		XmlNode federal = group.child("gCBS").rate("pCBS", definition.cbsRate());
		writeReduction(federal, definition.cbsReduction(), amounts.cbs());
		federal.money("vCBS", amounts.cbs().amount());
	}

	private void writeReduction(XmlNode node, BigDecimal reduction, RatedTax tax) {
		if (reduction != null) {
			node.child("gRed").rate("pRedAliq", reduction).rate("pAliqEfet", tax.rate());
		}
	}

	private void writeSimplesTax(XmlNode group, IbsCbsDefinition definition, IbsCbsTaxation amounts) {
		if (definition.simplesIbsRate() != null) {
			group.child("gIBSSN").rate("pIBSSN", definition.simplesIbsRate()).money("vIBSSN", amounts.simplesIbs().amount());
		}
		group.child("gCBSSN").rate("pCBSSN", definition.simplesCbsRate()).money("vCBSSN", amounts.simplesCbs().amount());
	}

	private void writeReference(XmlNode detail, ItemReferenceRequest reference) {
		if (reference == null) {
			return;
		}
		detail.child("DFeReferenciado").text("chaveAcesso", reference.accessKey())
				.text("nItem", Optional.ofNullable(reference.itemNumber()).map(String::valueOf).orElse(null));
	}

	private String codeName(IcmsGroup group) {
		if (group.isSimples()) {
			return "CSOSN";
		}
		return "CST";
	}

	private String gtin(String value) {
		return Optional.ofNullable(value).filter(StringUtils::hasText).orElse(InvoiceRequestValidator.WITHOUT_GTIN);
	}

}
