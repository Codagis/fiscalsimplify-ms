package com.fiscalimplify.fiscalimplify.sefaz.xml;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.stream.IntStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/**
 * Leitura e escrita de XML sem entidades externas nem DTD.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class XmlSupport {

	public static final String NFE_NAMESPACE = "http://www.portalfiscal.inf.br/nfe";

	public static final String DECLARATION = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>";

	public static Document newDocument() {
		try {
			return factory().newDocumentBuilder().newDocument();
		}
		catch (javax.xml.parsers.ParserConfigurationException exception) {
			throw new IllegalStateException(exception);
		}
	}

	public static Document parse(String xml) {
		try {
			var builder = factory().newDocumentBuilder();
			builder.setErrorHandler(null);
			return builder.parse(new InputSource(new StringReader(xml)));
		}
		catch (javax.xml.parsers.ParserConfigurationException | SAXException | IOException exception) {
			throw new IllegalArgumentException("XML ilegível.", exception);
		}
	}

	public static String write(Node node) {
		try {
			Transformer transformer = TransformerFactory.newDefaultInstance().newTransformer();
			transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
			transformer.setOutputProperty(OutputKeys.ENCODING, StandardCharsets.UTF_8.name());
			StringWriter writer = new StringWriter();
			transformer.transform(new DOMSource(node), new StreamResult(writer));
			return writer.toString();
		}
		catch (javax.xml.transform.TransformerException exception) {
			throw new IllegalStateException("Não foi possível escrever o XML.", exception);
		}
	}

	public static Optional<Element> find(Node parent, String name) {
		NodeList children = parent.getChildNodes();
		return IntStream.range(0, children.getLength())
				.mapToObj(children::item)
				.filter(Element.class::isInstance)
				.map(Element.class::cast)
				.flatMap(child -> matchOrDescend(child, name).stream())
				.findFirst();
	}

	public static Optional<String> text(Node parent, String name) {
		return find(parent, name).map(Element::getTextContent).map(String::trim);
	}

	private static Optional<Element> matchOrDescend(Element element, String name) {
		if (name.equals(element.getLocalName())) {
			return Optional.of(element);
		}
		return find(element, name);
	}

	private static DocumentBuilderFactory factory() throws javax.xml.parsers.ParserConfigurationException {
		DocumentBuilderFactory factory = DocumentBuilderFactory.newDefaultInstance();
		factory.setNamespaceAware(true);
		factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
		factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
		factory.setXIncludeAware(false);
		factory.setExpandEntityReferences(false);
		return factory;
	}

}
