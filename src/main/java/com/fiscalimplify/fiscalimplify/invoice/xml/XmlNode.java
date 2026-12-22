package com.fiscalimplify.fiscalimplify.invoice.xml;

import com.fiscalimplify.fiscalimplify.sefaz.xml.XmlSupport;
import com.fiscalimplify.fiscalimplify.taxrule.vo.Percentages;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import org.springframework.util.StringUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Escreve os grupos da NF-e na ordem do leiaute. Campos vazios não geram tag.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record XmlNode(Element element) {

	private static final int RATE_MINIMUM_SCALE = 2;

	public static XmlNode root(Document document, String name) {
		Element element = document.createElementNS(XmlSupport.NFE_NAMESPACE, name);
		document.appendChild(element);
		return new XmlNode(element);
	}

	public XmlNode child(String name) {
		Element child = element.getOwnerDocument().createElementNS(XmlSupport.NFE_NAMESPACE, name);
		element.appendChild(child);
		return new XmlNode(child);
	}

	public XmlNode attribute(String name, String value) {
		element.setAttribute(name, value);
		return this;
	}

	public XmlNode text(String name, String value) {
		if (StringUtils.hasText(value)) {
			child(name).element().setTextContent(clean(value));
		}
		return this;
	}

	public XmlNode money(String name, BigDecimal value) {
		return text(name, value.setScale(2, RoundingMode.UNNECESSARY).toPlainString());
	}

	public XmlNode moneyIfPositive(String name, BigDecimal value) {
		if (value.signum() > 0) {
			return money(name, value);
		}
		return this;
	}

	public XmlNode rate(String name, BigDecimal value) {
		BigDecimal rate = Percentages.orZero(value).stripTrailingZeros();
		return text(name, rate.setScale(Math.max(rate.scale(), RATE_MINIMUM_SCALE), RoundingMode.UNNECESSARY).toPlainString());
	}

	public XmlNode rateIfPositive(String name, BigDecimal value) {
		if (Percentages.orZero(value).signum() > 0) {
			return rate(name, value);
		}
		return this;
	}

	public XmlNode decimal(String name, BigDecimal value) {
		return text(name, value.stripTrailingZeros().toPlainString());
	}

	private static String clean(String value) {
		return Normalizer.normalize(value, Normalizer.Form.NFC)
				.replaceAll("[\u2013\u2014]", "-")
				.replaceAll("[\u201C\u201D]", "\"")
				.replaceAll("[\u2018\u2019]", "'")
				.replaceAll("\\s+", " ")
				.trim();
	}

}
