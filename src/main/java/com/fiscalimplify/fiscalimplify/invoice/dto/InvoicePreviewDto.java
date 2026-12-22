package com.fiscalimplify.fiscalimplify.invoice.dto;

import com.fiscalimplify.fiscalimplify.invoice.vo.InvoiceTotals;
import java.util.List;

/**
 * Cálculo da nota sem emitir: totais, tributos por item e avisos para conferência.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record InvoicePreviewDto(InvoiceTotals totals, List<ItemPreviewDto> items, List<String> warnings) {
}
