package com.fiscalimplify.fiscalimplify.security.dto;

import java.util.UUID;
import lombok.Data;

/**
 * Aplicação consumidora e a quantidade de empresas vinculadas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Data
public class ApiClientDto {

	private UUID id;

	private String clientId;

	private String name;

	private boolean active;

	private long companyCount;

}
