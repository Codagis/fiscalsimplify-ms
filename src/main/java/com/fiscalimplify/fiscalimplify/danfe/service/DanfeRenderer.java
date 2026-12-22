package com.fiscalimplify.fiscalimplify.danfe.service;

import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.danfe.vo.DanfeFile;
import com.fiscalimplify.fiscalimplify.sefaz.xml.XmlSupport;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;

/**
 * Gera o DANFE retrato em PDF a partir do XML autorizado, no leiaute de referência da NT 2026.010. Só imprime o
 * que está no XML.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
public class DanfeRenderer {

	public byte[] render(String processedXml) {
		Document xml = XmlSupport.parse(processedXml);
		DomainGuard.require(XmlSupport.find(xml, "protNFe").isPresent(), "invoice_not_authorized", "O DANFE só existe depois da autorização.");
		int unknownTotal = 0;
		int pages = draw(xml, unknownTotal).pages();
		return draw(xml, pages).content();
	}

	private DanfeFile draw(Document xml, int totalPages) {
		try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			document.getDocumentInformation().setTitle("DANFE");
			new DanfeLayout(xml, new DanfeCanvas(document), totalPages).draw();
			document.save(output);
			return new DanfeFile(output.toByteArray(), document.getNumberOfPages());
		}
		catch (IOException exception) {
			throw new IllegalStateException("Não foi possível gerar o DANFE.", exception);
		}
	}

}
