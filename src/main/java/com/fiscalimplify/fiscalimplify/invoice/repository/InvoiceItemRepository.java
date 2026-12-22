package com.fiscalimplify.fiscalimplify.invoice.repository;

import com.fiscalimplify.fiscalimplify.invoice.entity.InvoiceItem;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Escrita dos itens da nota.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, UUID> {

	List<InvoiceItem> findByInvoiceIdOrderByItemNumber(UUID invoiceId);

}
