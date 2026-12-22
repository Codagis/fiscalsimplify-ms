package com.fiscalimplify.fiscalimplify.sefaz.vo;

import java.time.Instant;
import java.util.Set;

/**
 * Resposta da SEFAZ: código, mensagem e, quando houver, o protocolo da nota. O XML do protocolo é guardado como
 * veio.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record SefazReply(String statusCode, String message, String accessKey, String protocol, Instant receivedAt,
		String digestValue, String protocolXml) {

	private static final Set<String> AUTHORIZED = Set.of("100", "150");

	private static final Set<String> DENIED = Set.of("110", "205", "301", "302", "303");

	private static final Set<String> IN_PROGRESS = Set.of("103", "104", "105");

	private static final Set<String> CANCELLED = Set.of("101", "151", "155");

	public boolean isAuthorized() {
		return AUTHORIZED.contains(statusCode) && protocol != null;
	}

	public boolean isDenied() {
		return DENIED.contains(statusCode);
	}

	public boolean isInProgress() {
		return IN_PROGRESS.contains(statusCode);
	}

	public boolean isCancelled() {
		return CANCELLED.contains(statusCode);
	}

	public boolean isDuplicate() {
		return "204".equals(statusCode);
	}

	public boolean isUnknownKey() {
		return "217".equals(statusCode);
	}

	public boolean isOperating() {
		return "107".equals(statusCode);
	}

}
