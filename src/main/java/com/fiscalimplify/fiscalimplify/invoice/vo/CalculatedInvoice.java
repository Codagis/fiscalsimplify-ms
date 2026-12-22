package com.fiscalimplify.fiscalimplify.invoice.vo;

import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceRequest;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxContext;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Pedido conferido e calculado, pronto para receber número e virar XML.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record CalculatedInvoice(Issuer issuer, FiscalEnvironment environment, OffsetDateTime issuedAt, InvoiceRequest request,
		TaxContext context, List<InvoiceLine> lines, InvoiceTotals totals, List<String> warnings) {
}
