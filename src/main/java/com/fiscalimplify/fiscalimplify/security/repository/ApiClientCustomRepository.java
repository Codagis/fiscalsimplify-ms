package com.fiscalimplify.fiscalimplify.security.repository;

import com.fiscalimplify.fiscalimplify.security.dto.ApiClientDto;
import com.fiscalimplify.fiscalimplify.security.dto.CompanyApiClientDto;
import java.util.List;
import java.util.UUID;

/**
 * Consultas das aplicações e do vínculo delas com as empresas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface ApiClientCustomRepository {

	boolean isLinked(UUID apiClientId, UUID companyId);

	void link(UUID apiClientId, UUID companyId);

	void unlink(UUID apiClientId, UUID companyId);

	List<ApiClientDto> search();

	List<CompanyApiClientDto> searchByCompany(UUID companyId);

}
