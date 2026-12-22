package com.fiscalimplify.fiscalimplify.danfe.service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Formatos brasileiros usados no DANFE. Valor ausente no XML fica em branco, nunca vira zero.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DanfeFormat {

	private static final Locale BRAZIL = Locale.of("pt", "BR");

	public static String money(Optional<String> value) {
		return value.map(DanfeFormat::toMoney).orElse("");
	}

	public static String toMoney(String value) {
		return String.format(BRAZIL, "%,.2f", new BigDecimal(value));
	}

	public static String toPercent(String value) {
		return decimal(Optional.of(value)) + "%";
	}

	public static String decimal(Optional<String> value) {
		return value.map(BigDecimal::new)
				.map(number -> String.format(BRAZIL, "%,." + Math.max(number.stripTrailingZeros().scale(), 2) + "f", number))
				.orElse("");
	}

	public static String percent(Optional<String> value) {
		return value.map(DanfeFormat::toPercent).orElse("");
	}

	public static String document(Optional<String> value) {
		return value.map(DanfeFormat::maskDocument).orElse("");
	}

	public static String zipCode(Optional<String> value) {
		return value.map(zip -> zip.replaceFirst("(\\d{5})(\\d{3})", "$1-$2")).orElse("");
	}

	public static String phone(Optional<String> value) {
		return value.map(phone -> phone.replaceFirst("^(\\d{2})(\\d{4,5})(\\d{4})$", "($1) $2-$3")).orElse("");
	}

	public static String number(String value) {
		return String.format("%09d", Long.parseLong(value)).replaceFirst("(\\d{3})(\\d{3})(\\d{3})", "$1.$2.$3");
	}

	public static String accessKey(String key) {
		return key.replaceAll("(.{4})(?=.)", "$1 ");
	}

	public static String date(Optional<String> value) {
		return value.map(OffsetDateTime::parse).map(DateTimeFormatter.ofPattern("dd/MM/yyyy")::format).orElse("");
	}

	public static String time(Optional<String> value) {
		return value.map(OffsetDateTime::parse).map(DateTimeFormatter.ofPattern("HH:mm:ss")::format).orElse("");
	}

	private static String maskDocument(String value) {
		if (value.length() == 11) {
			return value.replaceFirst("(.{3})(.{3})(.{3})(.{2})", "$1.$2.$3-$4");
		}
		return value.replaceFirst("(.{2})(.{3})(.{3})(.{4})(.{2})", "$1.$2.$3/$4-$5");
	}

}
