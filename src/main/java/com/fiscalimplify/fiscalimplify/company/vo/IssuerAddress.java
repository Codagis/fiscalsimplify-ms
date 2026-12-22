package com.fiscalimplify.fiscalimplify.company.vo;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import java.util.Optional;
import org.springframework.util.StringUtils;

/**
 * Endereço do emitente, que vai no XML exatamente como cadastrado.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record IssuerAddress(String street, String number, String complement, String district, String cityCode,
		String cityName, BrazilianState state, String zipCode, String phone) {

	public IssuerAddress {
		street = DomainGuard.text(street, 60, "O logradouro");
		number = DomainGuard.text(number, 60, "O número");
		complement = DomainGuard.optionalText(complement, 60, "O complemento");
		district = DomainGuard.text(district, 60, "O bairro");
		cityName = DomainGuard.text(cityName, 60, "O município");
		DomainGuard.notNull(state, "A UF");
		DomainGuard.require(state.ownsCity(cityCode), "invalid_city_code", "O código IBGE do município não pertence à UF.");
		zipCode = DomainGuard.matches(DomainGuard.notBlank(zipCode, "O CEP").replaceAll("\\D", ""), "\\d{8}", "CEP inválido.");
		phone = Optional.ofNullable(phone).map(value -> value.replaceAll("\\D", "")).filter(StringUtils::hasText).orElse(null);
		DomainGuard.require(phone == null || phone.matches("\\d{6,14}"), "invalid_phone", "Telefone inválido.");
	}

}
