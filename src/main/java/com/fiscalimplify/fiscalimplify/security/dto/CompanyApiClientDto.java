package com.fiscalimplify.fiscalimplify.security.dto;

import java.util.UUID;
import lombok.Data;

/**
 * Aplicação cadastrada e se ela está autorizada a emitir pela empresa consultada.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Data
public class CompanyApiClientDto {

	private UUID id;

	private String clientId;

	private String name;

	private boolean active;

	private boolean linked;

}
