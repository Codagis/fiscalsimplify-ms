package com.fiscalimplify.fiscalimplify.invoice.repository;

import com.fiscalimplify.fiscalimplify.commons.exception.ResourceNotFoundException;
import com.fiscalimplify.fiscalimplify.invoice.entity.Invoice;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Escrita das notas, sempre limitada à empresa.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface InvoiceRepository extends JpaRepository<Invoice, UUID>, InvoiceCustomRepository {

	Optional<Invoice> findByIdAndCompanyId(UUID id, UUID companyId);

	default Invoice getRequired(UUID companyId, UUID id) {
		return findByIdAndCompanyId(id, companyId).orElseThrow(() -> new ResourceNotFoundException("Nota não encontrada."));
	}

}
