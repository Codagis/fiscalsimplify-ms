package com.fiscalimplify.fiscalimplify.invoice.dto;

import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Item da nota. Com taxOverride, a tributação informada substitui a regra cadastrada.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record ItemRequest(
		@NotBlank @Size(max = 60) String productCode,
		@NotBlank @Size(max = 120) String description,
		@NotBlank String ncm,
		String gtin,
		@NotBlank @Size(max = 6) String unit,
		@NotNull @Positive @Digits(integer = 11, fraction = 4) BigDecimal quantity,
		@NotNull @PositiveOrZero @Digits(integer = 11, fraction = 10) BigDecimal unitPrice,
		@PositiveOrZero @Digits(integer = 13, fraction = 2) BigDecimal discount,
		@Valid TaxableUnitRequest taxableUnit,
		@Valid ItemReferenceRequest reference,
		@Valid TaxDefinition taxOverride) {
}
