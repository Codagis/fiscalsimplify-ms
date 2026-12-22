package com.fiscalimplify.fiscalimplify.invoice.vo;

import com.fiscalimplify.fiscalimplify.invoice.dto.ItemRequest;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ItemTaxation;

/**
 * Item do pedido já calculado.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record InvoiceLine(int number, ItemRequest request, ItemTaxation taxation) {
}
