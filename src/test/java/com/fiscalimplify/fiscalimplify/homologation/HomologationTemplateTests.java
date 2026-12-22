package com.fiscalimplify.fiscalimplify.homologation;

import static org.assertj.core.api.Assertions.assertThat;

import com.fiscalimplify.fiscalimplify.homologation.vo.HomologationScript;
import jakarta.validation.Validation;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * O modelo entregue ao usuário é lido pelo sistema e não emite enquanto houver campo a preencher.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
class HomologationTemplateTests {

	@Test
	void modeloIncompletoApontaOsCamposFiscaisPendentes() throws IOException {
		HomologationScript script = JsonMapper.builder().build().readValue(Files.readAllBytes(Path.of("docs/exemplos/roteiro-homologacao.json")), HomologationScript.class);
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			assertThat(factory.getValidator().validate(script).stream().map(violation -> violation.getPropertyPath().toString()))
					.contains("company.taxRegimeCode", "invoice.items[0].taxOverride.cfop", "invoice.items[0].taxOverride.icms.code", "invoice.payments[0].amount");
		}
	}

}
