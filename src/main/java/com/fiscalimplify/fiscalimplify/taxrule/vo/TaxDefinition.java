package com.fiscalimplify.fiscalimplify.taxrule.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Tributação completa de um item, como a contabilidade define. É o conteúdo da regra tributária e também da
 * sobrescrita por item.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record TaxDefinition(
		@NotBlank String cfop,
		@NotBlank String origin,
		String cest,
		String benefitCode,
		String simplesActivityCode,
		@NotNull @Valid IcmsDefinition icms,
		@Valid SubstitutionDefinition substitution,
		@Valid DestinationDefinition destination,
		@Valid IpiDefinition ipi,
		@Valid ContributionDefinition pis,
		@Valid ContributionDefinition cofins,
		@Valid IbsCbsDefinition ibsCbs,
		String legalNote) {
}
