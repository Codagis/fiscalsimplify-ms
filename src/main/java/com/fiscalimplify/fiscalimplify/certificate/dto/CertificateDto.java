package com.fiscalimplify.fiscalimplify.certificate.dto;

import java.time.Instant;
import java.util.UUID;
import lombok.Data;

/**
 * Metadados do certificado ativo. O arquivo e a senha nunca são devolvidos.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Data
public class CertificateDto {

	private UUID id;

	private UUID companyId;

	private String companyName;

	private String subject;

	private String document;

	private Instant notBefore;

	private Instant notAfter;

	private String thumbprint;

}
