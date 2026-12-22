package com.fiscalimplify.fiscalimplify.company.dto;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import com.fiscalimplify.fiscalimplify.company.vo.IssuerAddress;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Optional;

/**
 * Endereço brasileiro com código IBGE do município.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record AddressRequest(
		@NotBlank @Size(max = 60) String street,
		@NotBlank @Size(max = 60) String number,
		@Size(max = 60) String complement,
		@NotBlank @Size(max = 60) String district,
		@NotBlank String cityCode,
		@NotBlank @Size(max = 60) String cityName,
		@NotBlank String state,
		@NotBlank String zipCode,
		String phone) {

	public static AddressRequest from(Issuer issuer) {
		return new AddressRequest(issuer.getStreet(), issuer.getStreetNumber(), issuer.getComplement(), issuer.getDistrict(), issuer.getCityCode(),
				issuer.getCityName(), Optional.ofNullable(issuer.getState()).map(Enum::name).orElse(null), issuer.getZipCode(), issuer.getPhone());
	}

	public IssuerAddress toAddress() {
		return new IssuerAddress(street, number, complement, district, cityCode, cityName, BrazilianState.of(state), zipCode,
				phone);
	}

}
