package com.fiscalimplify.fiscalimplify.security.service;

import com.fiscalimplify.fiscalimplify.company.repository.IssuerRepository;
import com.fiscalimplify.fiscalimplify.security.dto.ApiClientDto;
import com.fiscalimplify.fiscalimplify.security.dto.ApiClientRequest;
import com.fiscalimplify.fiscalimplify.security.dto.CompanyApiClientDto;
import com.fiscalimplify.fiscalimplify.security.entity.ApiClient;
import com.fiscalimplify.fiscalimplify.security.repository.ApiClientRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastro das aplicações consumidoras e das empresas que cada uma pode usar.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ApiClientService {

	private final ApiClientRepository apiClientRepository;

	private final IssuerRepository issuerRepository;

	public UUID register(ApiClientRequest request) {
		return apiClientRepository.saveAndFlush(new ApiClient(request.clientId(), request.name())).getId();
	}

	public void registerLinked(ApiClientRequest request, UUID companyId) {
		link(register(request), companyId);
	}

	public void changeStatus(UUID apiClientId, boolean active) {
		ApiClient client = apiClientRepository.getRequired(apiClientId);
		if (active) {
			client.activate();
			return;
		}
		client.deactivate();
	}

	public void link(UUID apiClientId, UUID companyId) {
		apiClientRepository.getRequired(apiClientId);
		issuerRepository.getRequired(companyId);
		apiClientRepository.link(apiClientId, companyId);
	}

	public void unlink(UUID apiClientId, UUID companyId) {
		apiClientRepository.unlink(apiClientId, companyId);
	}

	@Transactional(readOnly = true)
	public List<CompanyApiClientDto> searchByCompany(UUID companyId) {
		issuerRepository.getRequired(companyId);
		return apiClientRepository.searchByCompany(companyId);
	}

	@Transactional(readOnly = true)
	public List<ApiClientDto> search() {
		return apiClientRepository.search();
	}

}
