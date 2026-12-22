package com.fiscalimplify.fiscalimplify.invoice.service;

import com.fiscalimplify.fiscalimplify.certificate.vo.A1Credential;
import com.fiscalimplify.fiscalimplify.commons.vo.AccessKey;
import com.fiscalimplify.fiscalimplify.invoice.vo.CalculatedInvoice;
import com.fiscalimplify.fiscalimplify.invoice.vo.SignedInvoice;
import com.fiscalimplify.fiscalimplify.invoice.xml.NfeXmlBuilder;
import com.fiscalimplify.fiscalimplify.sefaz.xml.NfeSchemaValidator;
import com.fiscalimplify.fiscalimplify.sefaz.xml.NfeSigner;
import com.fiscalimplify.fiscalimplify.sefaz.xml.XmlSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Transforma a nota calculada em XML assinado e validado no leiaute oficial.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
@RequiredArgsConstructor
public class InvoiceSigner {

	private final NfeXmlBuilder xmlBuilder;

	private final NfeSigner signer;

	private final NfeSchemaValidator schemaValidator;

	public SignedInvoice sign(CalculatedInvoice invoice, int series, long number, A1Credential credential) {
		AccessKey accessKey = xmlBuilder.newAccessKey(invoice, series, number);
		String xml = signer.sign(xmlBuilder.build(invoice, accessKey, series, number), credential);
		schemaValidator.requireValid(xml);
		String digest = XmlSupport.text(XmlSupport.parse(xml), "DigestValue").orElseThrow();
		return new SignedInvoice(accessKey, xml, digest);
	}

	public void requireValidLayout(CalculatedInvoice invoice, int series) {
		int sampleNumber = 1;
		AccessKey accessKey = xmlBuilder.newAccessKey(invoice, series, sampleNumber);
		schemaValidator.requireValidIgnoringSignature(XmlSupport.write(
				xmlBuilder.build(invoice, accessKey, series, sampleNumber).getDocumentElement()));
	}

}
