package com.fiscalimplify.fiscalimplify.danfe.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

/**
 * PDF do DANFE conferido pelo texto impresso, e código de barras conferido pelo exemplo oficial.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
class DanfeTests {

	private final DanfeRenderer renderer = new DanfeRenderer();

	@Test
	void codigoDeBarrasHibridoSegueOExemploDaNotaTecnica() {
		assertThat(Code128Encoder.encode("5225AB83")).containsExactly(105, 52, 25, 101, 33, 34, 99, 83, 30, 106);
	}

	@Test
	void imprimeOsDadosDoXmlEAMarcaDeHomologacao() throws IOException {
		String text = print(renderer.render(sample(1, "Pedido 1", "2")), 1);
		assertThat(text).contains("DANFE", "FOLHA 1/1", "11.222.333/0001-81", "2326 1211 2223", "323260000000001 - 22/12/2026 10:00:00",
				"1.234,50", "20,00%", "IBS UF", "cClassTrib 000001", "Pedido 1");
		assertThat(text.replace(" ", "")).contains("SEMVALORFISCAL");
	}

	@Test
	void notaDeProducaoNaoLevaMarca() throws IOException {
		assertThat(print(renderer.render(sample(1, "Pedido 1", "1")), 1)).satisfies(text -> assertThat(text.replace(" ", "")).doesNotContain("SEMVALORFISCAL"));
	}

	@Test
	void notaLongaContinuaEmOutrasFolhasSemPerderItens() throws IOException {
		byte[] pdf = renderer.render(sample(90, "observação ".repeat(450) + "FIM-DO-TEXTO", "2"));
		String text = print(pdf, 6);
		assertThat(text).contains("FOLHA 1/6", "FOLHA 6/6", "FIM-DO-TEXTO");
		assertThat(IntStream.rangeClosed(1, 90)).allMatch(item -> text.contains("COD" + item + "-"));
	}

	@Test
	void xmlSemProtocoloNaoGeraDanfe() {
		assertThatThrownBy(() -> renderer.render(sample(1, "x", "2").replaceAll("<protNFe.*</protNFe>", ""))).isInstanceOf(DomainRuleViolationException.class);
	}

	private String print(byte[] pdf, int pages) throws IOException {
		Files.write(Path.of("target", "danfe-" + pages + ".pdf"), pdf);
		try (PDDocument document = Loader.loadPDF(pdf)) {
			assertThat(document.getNumberOfPages()).isEqualTo(pages);
			return new PDFTextStripper().getText(document).replaceAll("\\s+", " ");
		}
	}

	private String sample(int items, String information, String environment) {
		String item = """
				<det nItem="%d"><prod><cProd>COD%d-</cProd><xProd>Camiseta de algodão com descrição comprida para ocupar mais de uma linha</xProd><NCM>61091000</NCM>\
				<CFOP>5102</CFOP><uCom>UN</uCom><qCom>10</qCom><vUnCom>123.45</vUnCom><vProd>1234.50</vProd></prod><imposto><ICMS><ICMS00><orig>0</orig><CST>00</CST>\
				<vBC>1234.50</vBC><pICMS>20.00</pICMS><vICMS>246.90</vICMS></ICMS00></ICMS><IBSCBS><CST>000</CST><cClassTrib>000001</cClassTrib><gIBSCBS><vBC>896.25</vBC>\
				<gIBSUF><pIBSUF>0.10</pIBSUF><vIBSUF>0.90</vIBSUF></gIBSUF><gIBSMun><pIBSMun>0.00</pIBSMun><vIBSMun>0.00</vIBSMun></gIBSMun>\
				<gCBS><pCBS>0.90</pCBS><vCBS>8.07</vCBS></gCBS></gIBSCBS></IBSCBS></imposto></det>""";
		String details = IntStream.rangeClosed(1, items).mapToObj(number -> item.formatted(number, number)).collect(Collectors.joining());
		return """
				<nfeProc xmlns="http://www.portalfiscal.inf.br/nfe"><NFe><infNFe Id="NFe23261211222333000181550010000000421936598342"><ide><natOp>Venda de mercadoria</natOp>\
				<serie>1</serie><nNF>42</nNF><dhEmi>2026-12-22T10:00:00-03:00</dhEmi><tpNF>1</tpNF><tpAmb>%s</tpAmb></ide><emit><CNPJ>11222333000181</CNPJ>\
				<xNome>Empresa de Teste Comércio de Confecções Ltda</xNome><enderEmit><xLgr>Avenida Beira Mar</xLgr><nro>100</nro><xBairro>Meireles</xBairro><xMun>Fortaleza</xMun>\
				<UF>CE</UF><CEP>60165121</CEP><fone>8533334444</fone></enderEmit><IE>060000015</IE><CRT>3</CRT></emit><dest><CNPJ>11444777000161</CNPJ>\
				<xNome>NF-E EMITIDA EM AMBIENTE DE HOMOLOGACAO - SEM VALOR</xNome><enderDest><xLgr>Rua A</xLgr><nro>10</nro><xBairro>Centro</xBairro><xMun>Fortaleza</xMun><UF>CE</UF>\
				<CEP>60000000</CEP></enderDest><IE>060000015</IE></dest>%s<total><ICMSTot><vBC>1234.50</vBC><vICMS>246.90</vICMS><vBCST>0.00</vBCST><vST>0.00</vST><vProd>1234.50</vProd>\
				<vFrete>0.00</vFrete><vSeg>0.00</vSeg><vDesc>0.00</vDesc><vIPI>0.00</vIPI><vOutro>0.00</vOutro><vNF>1234.50</vNF></ICMSTot><IBSCBSTot><gIBS><vIBSUF>0.90</vIBSUF>\
				<vIBSMun>0.00</vIBSMun></gIBS><gCBS><vCBS>8.07</vCBS></gCBS></IBSCBSTot></total><transp><modFrete>9</modFrete></transp><infAdic><infCpl>%s</infCpl></infAdic></infNFe></NFe>\
				<protNFe><infProt><dhRecbto>2026-12-22T10:00:00-03:00</dhRecbto><nProt>323260000000001</nProt></infProt></protNFe></nfeProc>""".formatted(environment, details, information);
	}

}
