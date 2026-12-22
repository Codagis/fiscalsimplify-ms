package com.fiscalimplify.fiscalimplify.taxrule.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.DomainEnum;
import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import java.util.Arrays;
import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Grupos de ICMS do leiaute, com os códigos (CST ou CSOSN) de cada um e o que ele calcula.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum IcmsGroup implements DomainEnum {

	ICMS00("Tributada integralmente", Set.of("00"), true, false, false, false, false),

	ICMS10("Tributada com substituição tributária", Set.of("10"), true, false, true, false, false),

	ICMS20("Com redução de base", Set.of("20"), true, true, false, false, false),

	ICMS30("Isenta com substituição tributária", Set.of("30"), false, false, true, false, false),

	ICMS40("Isenta, não tributada ou suspensa", Set.of("40", "41", "50"), false, false, false, false, false),

	ICMS51("Diferimento", Set.of("51"), true, true, false, true, false),

	ICMS60("ICMS já recolhido por substituição", Set.of("60"), false, false, false, false, false),

	ICMS70("Redução de base com substituição tributária", Set.of("70"), true, true, true, false, false),

	ICMS90("Outras", Set.of("90"), true, true, true, false, false),

	ICMSSN101("Simples com crédito", Set.of("101"), false, false, false, false, true),

	ICMSSN102("Simples sem crédito, isento, imune ou não tributado", Set.of("102", "103", "300", "400"), false, false, false, false, false),

	ICMSSN201("Simples com crédito e substituição tributária", Set.of("201"), false, false, true, false, true),

	ICMSSN202("Simples sem crédito e com substituição tributária", Set.of("202", "203"), false, false, true, false, false),

	ICMSSN500("Simples com ICMS já recolhido por substituição", Set.of("500"), false, false, false, false, false),

	ICMSSN900("Simples, outras", Set.of("900"), true, true, true, false, true);

	private final String label;

	private final Set<String> codes;

	private final boolean ownTax;

	private final boolean baseReduction;

	private final boolean substitution;

	private final boolean deferral;

	private final boolean credit;

	@Override
	public String getDescription() {
		return "Códigos " + String.join(", ", codes) + ".";
	}

	public boolean isSimples() {
		return name().startsWith("ICMSSN");
	}

	public boolean isOpen() {
		return this == ICMS90 || this == ICMSSN900;
	}

	public static IcmsGroup of(String code) {
		return Arrays.stream(values())
				.filter(group -> group.codes.contains(code))
				.findFirst()
				.orElseThrow(() -> new DomainRuleViolationException("unsupported_icms_code",
						"CST ou CSOSN não suportado: " + code + "."));
	}

}
