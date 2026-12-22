package com.fiscalimplify.fiscalimplify.danfe.service;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.util.Matrix;

/**
 * Superfície de desenho do DANFE em milímetros, com a origem no canto superior esquerdo da página A4.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public class DanfeCanvas {

	public static final float MARGIN = 8;

	public static final float WIDTH = 194;

	public static final float BOTTOM = 287;

	private static final float POINTS = 72 / 25.4f;

	private static final float LINE_POINTS = 0.4f;

	private static final float PADDING = 1;

	private static final float LABEL_SIZE = 5.2f;

	private static final Color LABEL_COLOR = new Color(90, 90, 90);

	private static final Color TITLE_COLOR = new Color(236, 236, 236);

	private static final Color WATERMARK_COLOR = new Color(225, 225, 225);

	private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();

	private final PDDocument document;

	private final PDFont regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

	private final PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

	private PDPageContentStream content;

	public DanfeCanvas(PDDocument document) {
		this.document = document;
	}

	public void openPage(String watermark) throws IOException {
		close();
		PDPage page = new PDPage(PDRectangle.A4);
		document.addPage(page);
		content = new PDPageContentStream(document, page);
		content.setLineWidth(LINE_POINTS);
		if (watermark != null) {
			writeWatermark(watermark);
		}
	}

	public void close() throws IOException {
		if (content != null) {
			content.close();
		}
	}

	public void box(float x, float y, float width, float height) throws IOException {
		content.addRect(x * POINTS, toY(y + height), width * POINTS, height * POINTS);
		content.stroke();
	}

	public void title(float y, float height, String text) throws IOException {
		content.setNonStrokingColor(TITLE_COLOR);
		content.addRect(MARGIN * POINTS, toY(y + height), WIDTH * POINTS, height * POINTS);
		content.fill();
		box(MARGIN, y, WIDTH, height);
		text(MARGIN + PADDING, y + height - 1.1f, text, 6.5f, true);
	}

	public void field(float x, float y, float width, float height, String label, String value) throws IOException {
		box(x, y, width, height);
		content.setNonStrokingColor(LABEL_COLOR);
		draw(x + PADDING, y + 2.3f, fit(label, width, LABEL_SIZE, false), LABEL_SIZE, false);
		text(x + PADDING, y + height - 1.2f, fit(value, width, 7.5f, false), 7.5f, false);
	}

	public void text(float x, float baseline, String text, float size, boolean strong) throws IOException {
		content.setNonStrokingColor(Color.BLACK);
		draw(x, baseline, clean(text), size, strong);
	}

	public void centered(float x, float width, float baseline, String text, float size, boolean strong) throws IOException {
		String visible = fit(text, width, size, strong);
		text(x + (width - measure(visible, size, strong)) / 2, baseline, visible, size, strong);
	}

	public void rightAligned(float right, float baseline, String text, float size) throws IOException {
		text(right - measure(clean(text), size, false), baseline, text, size, false);
	}

	public void barcode(float x, float y, float width, float height, String value) throws IOException {
		int quietModules = 10;
		List<Integer> widths = Code128Encoder.widths(value);
		float module = width / (widths.stream().mapToInt(Integer::intValue).sum() + 2 * quietModules);
		float position = x + quietModules * module;
		content.setNonStrokingColor(Color.BLACK);
		for (int index = 0; index < widths.size(); index++) {
			float bar = widths.get(index) * module;
			if (index % 2 == 0) {
				content.addRect(position * POINTS, toY(y + height), bar * POINTS, height * POINTS);
			}
			position += bar;
		}
		content.fill();
	}

	public List<String> wrap(String text, float width, float size) throws IOException {
		List<String> lines = new ArrayList<>();
		String current = "";
		for (String word : clean(text).split(" ")) {
			String remaining = word;
			String candidate = (current + " " + remaining).trim();
			if (measure(candidate, size, false) <= width) {
				current = candidate;
				continue;
			}
			if (!current.isEmpty()) {
				lines.add(current);
			}
			while (measure(remaining, size, false) > width) {
				int length = visibleLength(remaining, width, size, false);
				lines.add(remaining.substring(0, length));
				remaining = remaining.substring(length);
			}
			current = remaining;
		}
		if (!current.isEmpty()) {
			lines.add(current);
		}
		return lines;
	}

	private void writeWatermark(String text) throws IOException {
		float size = 60;
		double angle = Math.toRadians(50);
		float half = bold.getStringWidth(text) / 1000 * size / 2;
		float x = PDRectangle.A4.getWidth() / 2 - (float) Math.cos(angle) * half;
		float y = PAGE_HEIGHT / 2 - (float) Math.sin(angle) * half;
		content.setNonStrokingColor(WATERMARK_COLOR);
		content.beginText();
		content.setFont(bold, size);
		content.setTextMatrix(Matrix.getRotateInstance(angle, x, y));
		content.showText(text);
		content.endText();
	}

	private void draw(float x, float baseline, String text, float size, boolean strong) throws IOException {
		content.beginText();
		content.setFont(font(strong), size);
		content.newLineAtOffset(x * POINTS, toY(baseline));
		content.showText(text);
		content.endText();
	}

	private String fit(String text, float width, float size, boolean strong) throws IOException {
		String visible = clean(text);
		float available = width - 2 * PADDING;
		if (measure(visible, size, strong) <= available) {
			return visible;
		}
		return visible.substring(0, visibleLength(visible, available - measure("...", size, strong), size, strong)) + "...";
	}

	private int visibleLength(String text, float width, float size, boolean strong) throws IOException {
		int length = 1;
		while (length < text.length() && measure(text.substring(0, length + 1), size, strong) <= width) {
			length++;
		}
		return length;
	}

	private float measure(String text, float size, boolean strong) throws IOException {
		return font(strong).getStringWidth(text) / 1000 * size / POINTS;
	}

	private PDFont font(boolean strong) {
		if (strong) {
			return bold;
		}
		return regular;
	}

	private float toY(float y) {
		return PAGE_HEIGHT - y * POINTS;
	}

	private static String clean(String text) {
		return Optional.ofNullable(text).orElse("").replaceAll("\\s+", " ").replaceAll("[^\\x20-\\x7E\\u00A1-\\u00AC\\u00AE-\\u00FF]", "?").trim();
	}

}
