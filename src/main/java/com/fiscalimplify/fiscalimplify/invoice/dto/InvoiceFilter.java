package com.fiscalimplify.fiscalimplify.invoice.dto;

import com.fiscalimplify.fiscalimplify.invoice.enums.InvoiceStatus;
import java.time.LocalDate;

/**
 * Filtros da listagem de notas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record InvoiceFilter(InvoiceStatus status, LocalDate from, LocalDate to, String externalReference) {
}
