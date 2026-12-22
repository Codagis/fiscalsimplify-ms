package com.fiscalimplify.fiscalimplify.invoice.repository;

import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceDto;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceFilter;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;

/**
 * Consultas de notas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface InvoiceCustomRepository {

	Page<InvoiceDto> search(UUID companyId, InvoiceFilter filter, int page, int size);

	Optional<InvoiceDto> findDetail(UUID companyId, UUID invoiceId);

	Optional<InvoiceDto> findByAccessKey(UUID companyId, String accessKey);

	Optional<UUID> findByIdempotencyKey(UUID companyId, UUID apiClientId, String idempotencyKey);

}
