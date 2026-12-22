package com.fiscalimplify.fiscalimplify.invoice.dto;

import com.fiscalimplify.fiscalimplify.taxrule.vo.ItemTaxation;
import java.math.BigDecimal;

/**
 * Tributação calculada de um item.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record ItemPreviewDto(int itemNumber, String productCode, BigDecimal total, ItemTaxation taxation) {
}
