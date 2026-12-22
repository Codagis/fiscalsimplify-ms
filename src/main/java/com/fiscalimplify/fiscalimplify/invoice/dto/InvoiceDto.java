package com.fiscalimplify.fiscalimplify.invoice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Data;

/**
 * Nota emitida e a resposta da SEFAZ.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Data
public class InvoiceDto {

	private UUID id;

	private UUID companyId;

	private String externalReference;

	private int series;

	private long number;

	private String environment;

	private String accessKey;

	private String status;

	private Instant issuedAt;

	private String recipientDocument;

	private String recipientName;

	private BigDecimal totalAmount;

	private String statusCode;

	private String statusMessage;

	private String protocol;

	private Instant authorizedAt;

	private boolean numberBlocked;

}
