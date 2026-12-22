package com.fiscalimplify.fiscalimplify.security.repository;

import com.fiscalimplify.fiscalimplify.commons.exception.ResourceNotFoundException;
import com.fiscalimplify.fiscalimplify.security.entity.ApiClient;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Escrita das aplicações consumidoras.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface ApiClientRepository extends JpaRepository<ApiClient, UUID>, ApiClientCustomRepository {

	Optional<ApiClient> findByClientIdAndActiveTrue(String clientId);

	default ApiClient getRequired(UUID id) {
		return findById(id).orElseThrow(() -> new ResourceNotFoundException("Aplicação não encontrada."));
	}

}
