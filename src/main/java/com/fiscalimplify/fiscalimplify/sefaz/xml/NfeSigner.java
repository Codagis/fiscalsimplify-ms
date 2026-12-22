package com.fiscalimplify.fiscalimplify.sefaz.xml;

import com.fiscalimplify.fiscalimplify.certificate.vo.A1Credential;
import java.security.GeneralSecurityException;
import java.util.List;
import javax.xml.crypto.dsig.CanonicalizationMethod;
import javax.xml.crypto.dsig.DigestMethod;
import javax.xml.crypto.dsig.Reference;
import javax.xml.crypto.dsig.SignatureMethod;
import javax.xml.crypto.dsig.SignedInfo;
import javax.xml.crypto.dsig.Transform;
import javax.xml.crypto.dsig.XMLSignatureFactory;
import javax.xml.crypto.dsig.dom.DOMSignContext;
import javax.xml.crypto.dsig.keyinfo.KeyInfo;
import javax.xml.crypto.dsig.keyinfo.KeyInfoFactory;
import javax.xml.crypto.dsig.spec.C14NMethodParameterSpec;
import javax.xml.crypto.dsig.spec.TransformParameterSpec;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Assina a NF-e com XMLDSig enveloped (RSA-SHA1 e C14N, como exige o leiaute 4.00). Não guarda estado: cada
 * chamada usa apenas a credencial recebida.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
public class NfeSigner {

	private static final String SIGNED_ELEMENT = "infNFe";

	private static final String ID_ATTRIBUTE = "Id";

	public String sign(Document document, A1Credential credential) {
		Element information = XmlSupport.find(document, SIGNED_ELEMENT)
				.orElseThrow(() -> new IllegalArgumentException("XML sem infNFe."));
		information.setIdAttribute(ID_ATTRIBUTE, true);
		try {
			XMLSignatureFactory factory = XMLSignatureFactory.getInstance("DOM");
			Reference reference = factory.newReference("#" + information.getAttribute(ID_ATTRIBUTE),
					factory.newDigestMethod(DigestMethod.SHA1, null),
					List.of(factory.newTransform(Transform.ENVELOPED, (TransformParameterSpec) null),
							factory.newTransform(CanonicalizationMethod.INCLUSIVE, (TransformParameterSpec) null)),
					null, null);
			SignedInfo signedInfo = factory.newSignedInfo(
					factory.newCanonicalizationMethod(CanonicalizationMethod.INCLUSIVE, (C14NMethodParameterSpec) null),
					factory.newSignatureMethod(SignatureMethod.RSA_SHA1, null), List.of(reference));
			KeyInfoFactory keyInfoFactory = factory.getKeyInfoFactory();
			KeyInfo keyInfo = keyInfoFactory.newKeyInfo(List.of(keyInfoFactory.newX509Data(List.of(credential.certificate()))));
			factory.newXMLSignature(signedInfo, keyInfo)
					.sign(new DOMSignContext(credential.privateKey(), document.getDocumentElement()));
		}
		catch (GeneralSecurityException | javax.xml.crypto.MarshalException | javax.xml.crypto.dsig.XMLSignatureException exception) {
			throw new IllegalStateException("Não foi possível assinar a nota.", exception);
		}
		removeLineBreaks(document, "SignatureValue");
		removeLineBreaks(document, "X509Certificate");
		return XmlSupport.write(document.getDocumentElement());
	}

	private void removeLineBreaks(Document document, String name) {
		XmlSupport.find(document, name).ifPresent(element -> element.setTextContent(element.getTextContent().replaceAll("\\s", "")));
	}

}
