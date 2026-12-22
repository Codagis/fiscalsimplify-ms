package com.fiscalimplify.fiscalimplify.danfe.service;

import com.fiscalimplify.fiscalimplify.invoice.enums.FreightMode;
import com.fiscalimplify.fiscalimplify.sefaz.xml.XmlSupport;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.util.StringUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Disposição dos quadros do DANFE retrato: canhoto, emitente, destinatário, totais, transporte, itens e dados
 * adicionais, com continuação em novas páginas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public class DanfeLayout {

	private static final float LEFT = DanfeCanvas.MARGIN;

	private static final float ROW = 6.6f;

	private static final float TITLE = 4.2f;

	private static final float GAP = 1.4f;

	private static final float SMALL_LINE = 2.6f;

	private static final float SMALL = 6;

	private static final float[] ITEM_COLUMNS = {47, 15, 17, 17, 18, 27, 23, 30};

	private static final String[] ITEM_TITLES = {"DESCRIÇÃO DO PRODUTO / SERVIÇO", "CST / CFOP", "QTD / UN", "VLR UNIT", "VLR TOTAL",
			"BASES DE CÁLCULO", "ALÍQUOTAS", "VALOR DOS TRIBUTOS"};

	private static final Map<String, String> TAX_REGIMES = Map.of("1", "1 - SIMPLES NACIONAL", "2", "2 - SIMPLES NACIONAL, EXCESSO DE SUBLIMITE",
			"3", "3 - REGIME NORMAL", "4", "4 - MEI");

	private final DanfeCanvas canvas;

	private final int totalPages;

	private final Element identification;

	private final Element issuer;

	private final Element recipient;

	private final Element totals;

	private final Element transport;

	private final Element protocol;

	private final Element information;

	private int page;

	private float y;

	public DanfeLayout(Document xml, DanfeCanvas canvas, int totalPages) {
		this.canvas = canvas;
		this.totalPages = totalPages;
		this.information = group(xml, "infNFe");
		this.identification = group(information, "ide");
		this.issuer = group(information, "emit");
		this.recipient = group(information, "dest");
		this.totals = group(information, "total");
		this.transport = group(information, "transp");
		this.protocol = group(xml, "protNFe");
	}

	public void draw() throws IOException {
		openPage();
		drawRecipient();
		drawProductTotals();
		drawIcmsTotals();
		drawIbsCbsTotals();
		drawTransport();
		drawItems();
		drawAdditionalInformation();
		canvas.close();
	}

	private void openPage() throws IOException {
		page++;
		canvas.openPage(watermark());
		y = DanfeCanvas.MARGIN;
		if (page == 1) {
			drawReceipt();
		}
		drawHeader();
	}

	private String watermark() {
		if ("2".equals(value(identification, "tpAmb"))) {
			return "SEM VALOR FISCAL";
		}
		return null;
	}

	private void drawReceipt() throws IOException {
		float height = 15;
		float side = 32;
		float main = DanfeCanvas.WIDTH - side;
		canvas.box(LEFT, y, main, 7);
		List<String> lines = canvas.wrap("RECEBEMOS DE " + value(issuer, "xNome")
				+ " OS PRODUTOS/SERVIÇOS CONSTANTES DA NOTA FISCAL ELETRÔNICA INDICADA AO LADO", main - 2, SMALL);
		writeLines(LEFT + 1, y + 2.8f, lines);
		canvas.field(LEFT, y + 7, 45, 8, "DATA DE RECEBIMENTO", "");
		canvas.field(LEFT + 45, y + 7, main - 45, 8, "IDENTIFICAÇÃO E ASSINATURA DO RECEBEDOR", "");
		canvas.box(LEFT + main, y, side, height);
		canvas.centered(LEFT + main, side, y + 5, "NF-e", 9, true);
		canvas.centered(LEFT + main, side, y + 9, "Nº " + invoiceNumber(), 7, false);
		canvas.centered(LEFT + main, side, y + 12.5f, "SÉRIE " + series(), 7, false);
		y += height + 3;
	}

	private void drawHeader() throws IOException {
		float height = 31;
		float issuerWidth = 45;
		float titleWidth = 32;
		float keyWidth = DanfeCanvas.WIDTH - issuerWidth - titleWidth;
		drawIssuer(issuerWidth, height);
		drawTitle(LEFT + issuerWidth, titleWidth, height);
		drawAccessKey(LEFT + issuerWidth + titleWidth, keyWidth, height);
		y += height;
		float half = 110;
		String received = value(protocol, "nProt") + " - " + DanfeFormat.date(text(protocol, "dhRecbto")) + " " + DanfeFormat.time(text(protocol, "dhRecbto"));
		row(new float[] {half, DanfeCanvas.WIDTH - half}, "NATUREZA DA OPERAÇÃO", value(identification, "natOp"),
				"PROTOCOLO DE AUTORIZAÇÃO DE USO", received);
		row(new float[] {60, 70, 64}, "INSCRIÇÃO ESTADUAL", value(issuer, "IE"), "INSCRIÇÃO ESTADUAL DO SUBSTITUTO TRIBUTÁRIO", value(issuer, "IEST"),
				"CNPJ / CPF", document(issuer));
		row(new float[] {DanfeCanvas.WIDTH}, "CÓDIGO DO REGIME TRIBUTÁRIO", TAX_REGIMES.getOrDefault(value(issuer, "CRT"), ""));
		y += GAP;
	}

	private void drawIssuer(float width, float height) throws IOException {
		canvas.box(LEFT, y, width, height);
		float baseline = y + 5;
		List<String> names = canvas.wrap(value(issuer, "xNome"), (width - 4) * 0.72f, 6.5f);
		for (String line : names.stream().limit(3).toList()) {
			canvas.centered(LEFT, width, baseline, line, 8, true);
			baseline += 3.6f;
		}
		baseline += 0.6f;
		String street = joined(", ", value(issuer, "xLgr"), value(issuer, "nro"), value(issuer, "xCpl"), value(issuer, "xBairro"));
		String city = value(issuer, "xMun") + "/" + value(issuer, "UF") + " - CEP " + DanfeFormat.zipCode(text(issuer, "CEP"));
		List<String> address = new ArrayList<>(canvas.wrap(street, width - 4, SMALL).stream().limit(3).toList());
		address.addAll(canvas.wrap(city, width - 4, SMALL).stream().limit(2).toList());
		text(issuer, "fone").ifPresent(phone -> address.add("Fone: " + DanfeFormat.phone(Optional.of(phone))));
		for (String line : address) {
			canvas.centered(LEFT, width, baseline, line, SMALL, false);
			baseline += SMALL_LINE;
		}
	}

	private void drawTitle(float x, float width, float height) throws IOException {
		canvas.box(x, y, width, height);
		canvas.centered(x, width, y + 4.5f, "DANFE", 11, true);
		canvas.centered(x, width, y + 7.5f, "DOCUMENTO AUXILIAR DA", 5.5f, false);
		canvas.centered(x, width, y + 9.8f, "NOTA FISCAL ELETRÔNICA", 5.5f, false);
		canvas.text(x + 3, y + 14, "0 - ENTRADA", SMALL, false);
		canvas.text(x + 3, y + 17, "1 - SAÍDA", SMALL, false);
		canvas.box(x + width - 9, y + 11.8f, 6, 6);
		canvas.centered(x + width - 9, 6, y + 16.2f, value(identification, "tpNF"), 9, true);
		canvas.centered(x, width, y + 22, "Nº " + invoiceNumber(), 7.5f, true);
		canvas.centered(x, width, y + 25.3f, "SÉRIE " + series(), 7.5f, true);
		canvas.centered(x, width, y + 28.6f, "FOLHA " + page + "/" + totalPages, 7.5f, false);
	}

	private void drawAccessKey(float x, float width, float height) throws IOException {
		String key = information.getAttribute("Id").substring(3);
		canvas.box(x, y, width, height);
		canvas.barcode(x + 1, y + 1.5f, width - 2, 12, key);
		canvas.box(x, y + 15, width, 8);
		canvas.text(x + 1, y + 17.4f, "CHAVE DE ACESSO", 5.2f, false);
		canvas.centered(x, width, y + 21.4f, DanfeFormat.accessKey(key), 8, true);
		canvas.centered(x, width, y + 26.2f, "Consulte a autenticidade no portal nacional da NF-e", SMALL, false);
		canvas.centered(x, width, y + 29, "www.nfe.fazenda.gov.br/portal ou no site da SEFAZ autorizadora", SMALL, false);
	}

	private void drawRecipient() throws IOException {
		title("DESTINATÁRIO / REMETENTE");
		row(new float[] {112, 47, 35}, "NOME / RAZÃO SOCIAL", value(recipient, "xNome"), "CNPJ / CPF", document(recipient),
				"DATA DE EMISSÃO", DanfeFormat.date(text(identification, "dhEmi")));
		row(new float[] {92, 42, 25, 35}, "ENDEREÇO", joined(", ", value(recipient, "xLgr"), value(recipient, "nro"), value(recipient, "xCpl")),
				"BAIRRO / DISTRITO", value(recipient, "xBairro"), "CEP", DanfeFormat.zipCode(text(recipient, "CEP")),
				"DATA DE ENTRADA / SAÍDA", DanfeFormat.date(text(identification, "dhSaiEnt")));
		row(new float[] {67, 35, 10, 47, 35}, "MUNICÍPIO", value(recipient, "xMun"), "FONE / FAX", DanfeFormat.phone(text(recipient, "fone")),
				"UF", value(recipient, "UF"), "INSCRIÇÃO ESTADUAL", value(recipient, "IE"), "HORA DE SAÍDA", DanfeFormat.time(text(identification, "dhSaiEnt")));
		y += GAP;
	}

	private void drawProductTotals() throws IOException {
		title("TOTAL DOS PRODUTOS E TOTAL DA NOTA");
		Element icms = group(totals, "ICMSTot");
		row(new float[] {40, 38, 38, 38, 40}, "VALOR TOTAL DOS PRODUTOS", money(icms, "vProd"), "VALOR DO FRETE", money(icms, "vFrete"),
				"VALOR DO SEGURO", money(icms, "vSeg"), "DESCONTO", money(icms, "vDesc"), "OUTRAS DESPESAS", money(icms, "vOutro"));
		String total = DanfeFormat.money(text(totals, "vNFTot").or(() -> text(icms, "vNF")));
		row(new float[] {DanfeCanvas.WIDTH}, "VALOR TOTAL DA NOTA", total);
		y += GAP;
	}

	private void drawIcmsTotals() throws IOException {
		title("TOTAL DO ICMS / IPI");
		Element icms = group(totals, "ICMSTot");
		row(new float[] {40, 38, 38, 38, 40}, "BASE DE CÁLCULO DO ICMS", money(icms, "vBC"), "VALOR DO ICMS", money(icms, "vICMS"),
				"BASE DE CÁLCULO DO ICMS ST", money(icms, "vBCST"), "VALOR DO ICMS ST", money(icms, "vST"), "VALOR DO IPI", money(icms, "vIPI"));
		if (Stream.of("vFCP", "vFCPST", "vICMSUFDest", "vFCPUFDest").anyMatch(name -> isPositive(icms, name))) {
			row(new float[] {48, 48, 50, 48}, "VALOR DO FCP", money(icms, "vFCP"), "VALOR DO FCP RETIDO POR ST", money(icms, "vFCPST"),
					"VALOR DO DIFAL NA UF DE DESTINO", money(icms, "vICMSUFDest"), "VALOR DO FCP NA UF DE DESTINO", money(icms, "vFCPUFDest"));
		}
		y += GAP;
	}

	private void drawIbsCbsTotals() throws IOException {
		title("TOTAL DO IBS / CBS / IS");
		row(new float[] {48, 48, 50, 48}, "VALOR DA CBS", money(totals, "vCBS"), "VALOR DO IBS UF", money(totals, "vIBSUF"),
				"VALOR DO IBS MUNICÍPIO", money(totals, "vIBSMun"), "VALOR DO IMPOSTO SELETIVO", money(totals, "vIS"));
		y += GAP;
	}

	private void drawTransport() throws IOException {
		title("TRANSPORTADOR / VOLUMES TRANSPORTADOS");
		String mode = Arrays.stream(FreightMode.values())
				.filter(candidate -> candidate.getCode().equals(value(transport, "modFrete")))
				.map(candidate -> candidate.getCode() + " - " + candidate.getLabel())
				.findFirst().orElse("");
		row(new float[] {87, 60, 47}, "RAZÃO SOCIAL", value(transport, "xNome"), "FRETE POR CONTA", mode, "CNPJ / CPF", document(transport));
		if (XmlSupport.find(transport, "transporta").isPresent()) {
			row(new float[] {87, 50, 10, 47}, "ENDEREÇO", value(transport, "xEnder"), "MUNICÍPIO", value(transport, "xMun"), "UF", value(transport, "UF"),
					"INSCRIÇÃO ESTADUAL", value(transport, "IE"));
		}
		if (XmlSupport.find(transport, "vol").isPresent()) {
			row(new float[] {30, 70, 47, 47}, "QUANTIDADE", value(transport, "qVol"), "ESPÉCIE", value(transport, "esp"),
					"PESO BRUTO", DanfeFormat.decimal(text(transport, "pesoB")), "PESO LÍQUIDO", DanfeFormat.decimal(text(transport, "pesoL")));
		}
		y += GAP;
	}

	private void drawItems() throws IOException {
		drawItemsHeader();
		NodeList details = information.getElementsByTagNameNS(XmlSupport.NFE_NAMESPACE, "det");
		for (int index = 0; index < details.getLength(); index++) {
			drawItem((Element) details.item(index));
		}
		y += GAP;
	}

	private void drawItemsHeader() throws IOException {
		title("DADOS DOS PRODUTOS / SERVIÇOS");
		float x = LEFT;
		for (int column = 0; column < ITEM_COLUMNS.length; column++) {
			canvas.box(x, y, ITEM_COLUMNS[column], TITLE);
			canvas.centered(x, ITEM_COLUMNS[column], y + 2.9f, ITEM_TITLES[column], 5.2f, true);
			x += ITEM_COLUMNS[column];
		}
		y += TITLE;
	}

	private void drawItem(Element detail) throws IOException {
		Element product = group(detail, "prod");
		List<List<String>> columns = List.of(describe(detail, product), codes(detail, product),
				List.of(DanfeFormat.decimal(text(product, "qCom")), value(product, "uCom")), List.of(DanfeFormat.decimal(text(product, "vUnCom"))),
				List.of(money(product, "vProd")), bases(detail), rates(detail), amounts(detail));
		int lines = columns.stream().mapToInt(List::size).max().orElse(1);
		float height = lines * SMALL_LINE + 1.4f;
		if (y + height > DanfeCanvas.BOTTOM) {
			openPage();
			drawItemsHeader();
		}
		float x = LEFT;
		for (int column = 0; column < ITEM_COLUMNS.length; column++) {
			canvas.box(x, y, ITEM_COLUMNS[column], height);
			drawItemColumn(x, ITEM_COLUMNS[column], columns.get(column), column);
			x += ITEM_COLUMNS[column];
		}
		y += height;
	}

	private void drawItemColumn(float x, float width, List<String> lines, int column) throws IOException {
		boolean leftAligned = column < 2;
		float baseline = y + SMALL_LINE;
		for (String line : lines) {
			String[] parts = line.split("\t");
			if (leftAligned || parts.length > 1) {
				canvas.text(x + 1, baseline, parts[0], SMALL, false);
			}
			if (!leftAligned) {
				canvas.rightAligned(x + width - 1, baseline, parts[parts.length - 1], SMALL);
			}
			baseline += SMALL_LINE;
		}
	}

	private List<String> describe(Element detail, Element product) throws IOException {
		float width = ITEM_COLUMNS[0] - 2;
		List<String> lines = new ArrayList<>(canvas.wrap(value(product, "cProd") + " - " + value(product, "xProd"), width, SMALL));
		lines.addAll(canvas.wrap(value(detail, "infAdProd"), width, SMALL));
		if (text(detail, "vICMSST").isPresent()) {
			lines.addAll(canvas.wrap("ICMS ST: base " + money(detail, "vBCST") + ", alíquota " + DanfeFormat.percent(text(detail, "pICMSST"))
					+ ", valor " + money(detail, "vICMSST"), width, SMALL));
		}
		String classification = text(detail, "cClassTrib").map(code -> " cClassTrib " + code).orElse("");
		lines.addAll(canvas.wrap("NCM " + value(product, "NCM") + classification, width, SMALL));
		return lines;
	}

	private List<String> codes(Element detail, Element product) {
		Element icms = group(detail, "ICMS");
		String code = value(icms, "orig") + text(icms, "CST").or(() -> text(icms, "CSOSN")).orElse("");
		return List.of("CST " + code, "CFOP " + value(product, "CFOP"));
	}

	private List<String> bases(Element detail) {
		Map<String, Optional<String>> values = new LinkedHashMap<>();
		values.put("ICMS", nested(detail, "ICMS", "vBC").map(DanfeFormat::toMoney));
		values.put("IBS / CBS", nested(detail, "gIBSCBS", "vBC").map(DanfeFormat::toMoney));
		values.put("IPI", nested(detail, "IPITrib", "vBC").map(DanfeFormat::toMoney));
		return present(values);
	}

	private List<String> rates(Element detail) {
		return present(taxes(nested(detail, "ICMS", "pICMS").map(DanfeFormat::toPercent), effectiveRate(detail, "gIBSUF", "pIBSUF"),
				effectiveRate(detail, "gIBSMun", "pIBSMun"), effectiveRate(detail, "gCBS", "pCBS"),
				nested(detail, "IPITrib", "pIPI").map(DanfeFormat::toPercent)));
	}

	private List<String> amounts(Element detail) {
		return present(taxes(nested(detail, "ICMS", "vICMS").map(DanfeFormat::toMoney), nested(detail, "gIBSUF", "vIBSUF").map(DanfeFormat::toMoney),
				nested(detail, "gIBSMun", "vIBSMun").map(DanfeFormat::toMoney), nested(detail, "gCBS", "vCBS").map(DanfeFormat::toMoney),
				nested(detail, "IPITrib", "vIPI").map(DanfeFormat::toMoney)));
	}

	private Optional<String> effectiveRate(Element detail, String group, String rate) {
		return nested(detail, group, "pAliqEfet").or(() -> nested(detail, group, rate)).map(DanfeFormat::toPercent);
	}

	private static List<String> present(Map<String, Optional<String>> values) {
		return values.entrySet().stream()
				.flatMap(entry -> entry.getValue().map(value -> entry.getKey() + "\t" + value).stream())
				.toList();
	}

	private static Map<String, Optional<String>> taxes(Optional<String> icms, Optional<String> ibsState, Optional<String> ibsCity, Optional<String> cbs, Optional<String> ipi) {
		Map<String, Optional<String>> values = new LinkedHashMap<>();
		values.put("ICMS", icms);
		values.put("IBS UF", ibsState);
		values.put("IBS MUN", ibsCity);
		values.put("CBS", cbs);
		values.put("IPI", ipi);
		return values;
	}

	private void drawAdditionalInformation() throws IOException {
		float minimumHeight = 26;
		float textWidth = 130;
		List<String> lines = canvas.wrap(joined(" ", value(information, "infCpl"), value(information, "infAdFisco")), textWidth - 2, SMALL);
		int written = 0;
		do {
			if (y + TITLE + minimumHeight > DanfeCanvas.BOTTOM) {
				openPage();
			}
			title("DADOS ADICIONAIS");
			int capacity = (int) ((DanfeCanvas.BOTTOM - y - 5) / SMALL_LINE);
			List<String> visible = lines.subList(written, Math.min(lines.size(), written + capacity));
			float height = Math.max(minimumHeight, visible.size() * SMALL_LINE + 5);
			canvas.field(LEFT, y, textWidth, height, "INFORMAÇÕES COMPLEMENTARES", "");
			canvas.field(LEFT + textWidth, y, DanfeCanvas.WIDTH - textWidth, height, "RESERVADO AO FISCO", "");
			writeLines(LEFT + 1, y + 5, visible);
			y += height;
			written += visible.size();
		}
		while (written < lines.size());
	}

	private void writeLines(float x, float baseline, List<String> lines) throws IOException {
		float position = baseline;
		for (String line : lines) {
			canvas.text(x, position, line, SMALL, false);
			position += SMALL_LINE;
		}
	}

	private void title(String text) throws IOException {
		canvas.title(y, TITLE, text);
		y += TITLE;
	}

	private void row(float[] widths, String... labelsAndValues) throws IOException {
		float x = LEFT;
		for (int column = 0; column < widths.length; column++) {
			canvas.field(x, y, widths[column], ROW, labelsAndValues[2 * column], labelsAndValues[2 * column + 1]);
			x += widths[column];
		}
		y += ROW;
	}

	private String invoiceNumber() {
		return DanfeFormat.number(value(identification, "nNF"));
	}

	private String series() {
		return "%03d".formatted(Integer.parseInt(value(identification, "serie")));
	}

	private static boolean isPositive(Element parent, String name) {
		return text(parent, name).map(BigDecimal::new).filter(number -> number.signum() > 0).isPresent();
	}

	private static String document(Element parent) {
		return DanfeFormat.document(text(parent, "CNPJ").or(() -> text(parent, "CPF")));
	}

	private static String money(Element parent, String name) {
		return DanfeFormat.money(text(parent, name));
	}

	private static Optional<String> nested(Element parent, String group, String name) {
		return XmlSupport.find(parent, group).flatMap(element -> text(element, name));
	}

	private static Element group(Node parent, String name) {
		return XmlSupport.find(parent, name).orElseThrow(() -> new IllegalArgumentException("XML sem o grupo " + name + "."));
	}

	private static Optional<String> text(Element parent, String name) {
		return XmlSupport.text(parent, name);
	}

	private static String value(Element parent, String name) {
		return text(parent, name).orElse("");
	}

	private static String joined(String separator, String... values) {
		return Arrays.stream(values).filter(StringUtils::hasText).collect(Collectors.joining(separator));
	}

}
