package com.fiscalimplify.fiscalimplify.company.dto;

import java.util.UUID;
import lombok.Data;

/**
 * Linha da listagem administrativa de empresas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Data
public class IssuerSummaryDto {

	private UUID id;

	private String cnpj;

	private String legalName;

	private String state;

	private boolean active;

}
