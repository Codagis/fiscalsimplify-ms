package com.fiscalimplify.fiscalimplify.sefaz.xml;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXParseException;

/**
 * Reúne todos os erros de validação do XSD, em vez de parar no primeiro.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RequiredArgsConstructor
class CollectingErrorHandler implements ErrorHandler {

	private final List<String> errors;

	@Override
	public void warning(SAXParseException exception) {
		errors.add(exception.getMessage());
	}

	@Override
	public void error(SAXParseException exception) {
		errors.add(exception.getMessage());
	}

	@Override
	public void fatalError(SAXParseException exception) {
		errors.add(exception.getMessage());
	}

}
