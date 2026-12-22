package com.fiscalimplify.fiscalimplify.support;

import com.fiscalimplify.fiscalimplify.sefaz.xml.XmlSupport;
import java.security.cert.Certificate;
import javax.xml.crypto.dsig.XMLSignatureFactory;
import javax.xml.crypto.dsig.dom.DOMValidateContext;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * Valida a assinatura XMLDSig de uma nota com o certificado informado, como a SEFAZ faz.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public final class SignatureCheck {

	private SignatureCheck() {
	}

	public static boolean isValid(Document document, Certificate certificate) {
		Element information = XmlSupport.find(document, "infNFe").orElseThrow();
		information.setIdAttribute("Id", true);
		Node signature = XmlSupport.find(document, "Signature").orElseThrow();
		try {
			DOMValidateContext context = new DOMValidateContext(certificate.getPublicKey(), signature);
			context.setProperty("org.jcp.xml.dsig.secureValidation", false);
			return XMLSignatureFactory.getInstance("DOM").unmarshalXMLSignature(context).validate(context);
		}
		catch (javax.xml.crypto.MarshalException | javax.xml.crypto.dsig.XMLSignatureException exception) {
			throw new IllegalStateException(exception);
		}
	}

}
