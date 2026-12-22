package com.fiscalimplify.fiscalimplify.company.repository;

import com.fiscalimplify.fiscalimplify.commons.exception.ResourceNotFoundException;
import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Escrita das empresas emitentes.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface IssuerRepository extends JpaRepository<Issuer, UUID>, IssuerCustomRepository {

	boolean existsByCnpj(String cnpj);

	Optional<Issuer> findByCnpj(String cnpj);

	default Issuer getRequired(UUID id) {
		return findById(id).orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada."));
	}

}
