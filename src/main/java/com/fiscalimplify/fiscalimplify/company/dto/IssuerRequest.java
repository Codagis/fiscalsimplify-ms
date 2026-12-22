package com.fiscalimplify.fiscalimplify.company.dto;

import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import com.fiscalimplify.fiscalimplify.company.enums.TaxRegime;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Optional;

/**
 * Cadastro ou atualização da empresa emitente. O regime usa o código do CRT (1 a 4).
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record IssuerRequest(
		@NotBlank String cnpj,
		@NotBlank @Size(max = 60) String legalName,
		@Size(max = 60) String tradeName,
		@NotBlank String stateRegistration,
		@NotNull @Min(1) @Max(4) Integer taxRegimeCode,
		String ibsCbsRegimeCode,
		Boolean icmsBaseIncludesIbsCbs,
		@NotNull @Valid AddressRequest address) {

	public static IssuerRequest from(Issuer issuer) {
		return new IssuerRequest(issuer.getCnpj(), issuer.getLegalName(), issuer.getTradeName(), issuer.getStateRegistration(),
				Optional.ofNullable(issuer.getTaxRegime()).map(TaxRegime::getCode).orElse(null), issuer.getIbsCbsRegimeCode(),
				issuer.getIcmsBaseIncludesIbsCbs(), AddressRequest.from(issuer));
	}
}
