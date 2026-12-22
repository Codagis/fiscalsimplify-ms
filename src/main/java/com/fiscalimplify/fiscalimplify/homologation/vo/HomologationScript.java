package com.fiscalimplify.fiscalimplify.homologation.vo;

import com.fiscalimplify.fiscalimplify.company.dto.IssuerRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceRequest;
import com.fiscalimplify.fiscalimplify.taxrule.dto.TaxRuleRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Dados da nota de teste lidos de um arquivo JSON: empresa, série, regras tributárias, certificado e o pedido.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record HomologationScript(@NotNull @Valid IssuerRequest company, @NotNull @Min(0) @Max(889) Integer series, Long nextNumber,
		@NotBlank String certificateFile, @NotNull List<@Valid TaxRuleRequest> taxRules, @NotBlank String idempotencyKey,
		@NotNull @Valid InvoiceRequest invoice) {
}
