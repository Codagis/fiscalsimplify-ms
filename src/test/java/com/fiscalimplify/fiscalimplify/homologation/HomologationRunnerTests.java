package com.fiscalimplify.fiscalimplify.homologation;

import static org.assertj.core.api.Assertions.assertThat;

import com.fiscalimplify.fiscalimplify.homologation.vo.HomologationScript;
import com.fiscalimplify.fiscalimplify.support.Samples;
import com.fiscalimplify.fiscalimplify.support.SecurityTestSupport;
import com.fiscalimplify.fiscalimplify.support.TestCertificates;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.json.JsonMapper;

/**
 * Roteiro da primeira nota pela linha de comando, com a SEFAZ simulada.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
class HomologationRunnerTests extends SecurityTestSupport {

	private static final Path FILE = write();

	@DynamicPropertySource
	static void registerRunner(DynamicPropertyRegistry registry) {
		registry.add("fiscalsimplify.homologation-runner.enabled", () -> "true");
		registry.add("fiscalsimplify.homologation-runner.file", FILE::toString);
		registry.add("fiscalsimplify.homologation-runner.certificate-password", () -> TestCertificates.PASSWORD);
	}

	@Test
	void roteiroEmiteANotaAoSubirAAplicacao() {
		Map<String, Object> invoice = jdbcTemplate.queryForMap("SELECT status, environment, number FROM invoice WHERE idempotency_key = 'primeira-nota'");
		assertThat(invoice).containsEntry("status", "AUTHORIZED").containsEntry("environment", "HOMOLOGATION");
		assertThat(FILE.getParent().toFile().list()).anyMatch(name -> name.endsWith("-danfe.pdf")).anyMatch(name -> name.endsWith("-procNFe.xml"));
	}

	private static Path write() {
		try {
			Path directory = Files.createTempDirectory("fiscal-roteiro");
			Files.write(directory.resolve("certificado.pfx"), TestCertificates.pkcs12("second"));
			HomologationScript script = new HomologationScript(Samples.company(TestCertificates.SECOND_CNPJ, 3), 1, null, "certificado.pfx", List.of(), "primeira-nota", Samples.sale());
			return Files.write(directory.resolve("roteiro.json"), JsonMapper.builder().build().writeValueAsBytes(script));
		}
		catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

}
