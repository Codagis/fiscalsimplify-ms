package com.fiscalimplify.fiscalimplify.sefaz.xml;

import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.transform.dom.DOMSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.springframework.stereotype.Component;
import org.xml.sax.SAXException;

/**
 * Valida a nota no XSD oficial (pacote PL_010i v1.03) antes de qualquer envio.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
public class NfeSchemaValidator {

	private static final String SCHEMA = "/schemas/nfe/PL_010i_v1.03/nfe_v4.00.xsd";

	private static final String MISSING_SIGNATURE = "The content of element 'NFe' is not complete";

	private final Schema schema;

	public NfeSchemaValidator() throws SAXException {
		SchemaFactory factory = SchemaFactory.newDefaultInstance();
		factory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
		this.schema = factory.newSchema(getClass().getResource(SCHEMA));
	}

	public void requireValid(String signedXml) {
		requireNoErrors(collectErrors(signedXml));
	}

	public void requireValidIgnoringSignature(String unsignedXml) {
		requireNoErrors(collectErrors(unsignedXml).stream().filter(error -> !error.contains(MISSING_SIGNATURE)).toList());
	}

	private void requireNoErrors(List<String> errors) {
		DomainGuard.require(errors.isEmpty(), "invalid_nfe_layout",
				"A nota não atende ao leiaute oficial: " + String.join(" | ", errors.stream().limit(5).toList()));
	}

	private List<String> collectErrors(String xml) {
		List<String> errors = new ArrayList<>();
		try {
			Validator validator = schema.newValidator();
			validator.setErrorHandler(new CollectingErrorHandler(errors));
			validator.validate(new DOMSource(XmlSupport.parse(xml)));
		}
		catch (SAXException | IOException exception) {
			errors.add(exception.getMessage());
		}
		return errors;
	}

}
