package com.fiscalimplify.fiscalimplify.commons.enums;

import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import java.time.ZoneId;
import java.util.Arrays;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Unidade federativa com o código do IBGE e o fuso horário usado na data de emissão da nota.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum BrazilianState implements DomainEnum {

	AC("Acre", "12", "America/Rio_Branco"),
	AL("Alagoas", "27", "America/Maceio"),
	AM("Amazonas", "13", "America/Manaus"),
	AP("Amapá", "16", "America/Belem"),
	BA("Bahia", "29", "America/Bahia"),
	CE("Ceará", "23", "America/Fortaleza"),
	DF("Distrito Federal", "53", "America/Sao_Paulo"),
	ES("Espírito Santo", "32", "America/Sao_Paulo"),
	GO("Goiás", "52", "America/Sao_Paulo"),
	MA("Maranhão", "21", "America/Fortaleza"),
	MG("Minas Gerais", "31", "America/Sao_Paulo"),
	MS("Mato Grosso do Sul", "50", "America/Campo_Grande"),
	MT("Mato Grosso", "51", "America/Cuiaba"),
	PA("Pará", "15", "America/Belem"),
	PB("Paraíba", "25", "America/Fortaleza"),
	PE("Pernambuco", "26", "America/Recife"),
	PI("Piauí", "22", "America/Fortaleza"),
	PR("Paraná", "41", "America/Sao_Paulo"),
	RJ("Rio de Janeiro", "33", "America/Sao_Paulo"),
	RN("Rio Grande do Norte", "24", "America/Fortaleza"),
	RO("Rondônia", "11", "America/Porto_Velho"),
	RR("Roraima", "14", "America/Boa_Vista"),
	RS("Rio Grande do Sul", "43", "America/Sao_Paulo"),
	SC("Santa Catarina", "42", "America/Sao_Paulo"),
	SE("Sergipe", "28", "America/Maceio"),
	SP("São Paulo", "35", "America/Sao_Paulo"),
	TO("Tocantins", "17", "America/Araguaina");

	private final String label;

	private final String ibgeCode;

	private final String zoneName;

	@Override
	public String getDescription() {
		return label;
	}

	public ZoneId zone() {
		return ZoneId.of(zoneName);
	}

	public boolean ownsCity(String cityCode) {
		return cityCode != null && cityCode.matches("\\d{7}") && cityCode.startsWith(ibgeCode);
	}

	public static BrazilianState of(String acronym) {
		return Arrays.stream(values())
				.filter(state -> state.name().equalsIgnoreCase(acronym))
				.findFirst()
				.orElseThrow(() -> new DomainRuleViolationException("invalid_state", "UF inválida: " + acronym + "."));
	}

}
