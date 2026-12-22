package com.fiscalimplify.fiscalimplify.support;

import com.fiscalimplify.fiscalimplify.certificate.service.A1CertificateReader;
import com.fiscalimplify.fiscalimplify.certificate.vo.A1Credential;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Gera, com o keytool do JDK, uma autoridade de teste e certificados A1 no formato da ICP-Brasil.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public final class TestCertificates {

	public static final String PASSWORD = "senha-de-teste";

	public static final String FIRST_CNPJ = "11222333000181";

	public static final String SECOND_CNPJ = "11444777000161";

	private static final TestCertificates INSTANCE = new TestCertificates();

	private final Path directory;

	private TestCertificates() {
		try {
			directory = Files.createTempDirectory("fiscal-certs");
			run("-genkeypair", "-alias", "ca", "-keyalg", "RSA", "-keysize", "2048", "-dname", "CN=AC TESTE, O=ICP-Brasil, C=BR",
					"-ext", "bc:c", "-validity", "3650", "-keystore", "ca.p12");
			run("-exportcert", "-alias", "ca", "-keystore", "ca.p12", "-file", "ca.crt");
			issue("server", "CN=localhost, O=ICP-Brasil, C=BR", "san=dns:localhost,ip:127.0.0.1", "-1d", "365");
			issue("first", "CN=EMPRESA UM, O=ICP-Brasil, C=BR", "2.5.29.17=" + alternativeName(FIRST_CNPJ), "-1d", "365");
			issue("second", "CN=EMPRESA DOIS:" + SECOND_CNPJ + ", O=ICP-Brasil, C=BR", "ku=digitalSignature", "-1d", "365");
			issue("expired", "CN=EMPRESA UM:" + FIRST_CNPJ + ", O=ICP-Brasil, C=BR", "ku=digitalSignature", "-10d", "5");
		}
		catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	public static byte[] pkcs12(String name) {
		try {
			return Files.readAllBytes(path(name));
		}
		catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	public static Path path(String name) {
		return INSTANCE.directory.resolve(name + ".p12");
	}

	public static A1Credential credential(String name) {
		return new A1CertificateReader().read(pkcs12(name), PASSWORD);
	}

	public static X509Certificate authority() {
		return credential("ca").certificate();
	}

	private void issue(String name, String subject, String extension, String start, String validity) {
		String store = name + ".p12";
		run("-genkeypair", "-alias", name, "-keyalg", "RSA", "-keysize", "2048", "-dname", subject, "-keystore", store);
		run("-certreq", "-alias", name, "-keystore", store, "-file", name + ".csr");
		run("-gencert", "-alias", "ca", "-keystore", "ca.p12", "-infile", name + ".csr", "-outfile", name + ".crt", "-ext", extension,
				"-startdate", start, "-validity", validity);
		run("-importcert", "-alias", "ca", "-keystore", store, "-file", "ca.crt");
		run("-importcert", "-alias", name, "-keystore", store, "-file", name + ".crt");
	}

	private static String alternativeName(String cnpj) {
		return "301BA01906" + "0560" + "4C010303" + "A010040E" + HexFormat.of().formatHex(cnpj.getBytes(StandardCharsets.US_ASCII));
	}

	private void run(String... arguments) {
		List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "keytool").toString()));
		command.addAll(List.of(arguments));
		command.addAll(List.of("-storetype", "PKCS12", "-storepass", PASSWORD, "-noprompt"));
		try {
			Process process = new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true).start();
			String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
			if (process.waitFor() != 0) {
				throw new IllegalStateException(output);
			}
		}
		catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
		catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(exception);
		}
	}

}
