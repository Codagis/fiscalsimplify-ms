package com.fiscalimplify.fiscalimplify.certificate.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fiscalimplify.fiscalimplify.certificate.config.CertificateProperties;
import com.fiscalimplify.fiscalimplify.certificate.vo.WrappedKey;
import com.fiscalimplify.fiscalimplify.support.TestCertificates;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

/**
 * Leitura do e-CNPJ e proteção do certificado em repouso.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
class CertificateTests {

	private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);

	private static final String NEW_KEY = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.US_ASCII));

	private final A1CertificateReader reader = new A1CertificateReader();

	@Test
	void encontraCnpjNoCampoDaIcpBrasilENoNomeComum() {
		assertThat(reader.holder(TestCertificates.credential("first").certificate()).value()).isEqualTo(TestCertificates.FIRST_CNPJ);
		assertThat(reader.holder(TestCertificates.credential("second").certificate()).value()).isEqualTo(TestCertificates.SECOND_CNPJ);
	}

	@Test
	void recusaSenhaErradaSemRevelarDetalhes() {
		assertThatThrownBy(() -> reader.read(TestCertificates.pkcs12("first"), "errada")).hasMessage("Certificado inválido ou senha incorreta.");
	}

	@Test
	void trocaDeChaveMestraMantemLeituraDoQueJaExistia() {
		EnvelopeCipher before = new EnvelopeCipher(new CertificateProperties(KEY, null));
		WrappedKey key = before.newDataKey("empresa:1");
		EnvelopeCipher after = new EnvelopeCipher(new CertificateProperties(NEW_KEY, KEY));
		assertThat(after.unwrap(key.wrapped(), key.masterKeyId(), "empresa:1")).isEqualTo(key.plain());
		EnvelopeCipher withoutOld = new EnvelopeCipher(new CertificateProperties(NEW_KEY, null));
		assertThatThrownBy(() -> withoutOld.unwrap(key.wrapped(), key.masterKeyId(), "empresa:1")).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void conteudoCifradoNaoAbreEmOutroContextoNemAdulterado() {
		EnvelopeCipher cipher = new EnvelopeCipher(new CertificateProperties(KEY, null));
		byte[] key = cipher.newDataKey("a").plain();
		byte[] sealed = cipher.seal(key, "segredo".getBytes(StandardCharsets.UTF_8), "empresa:1");
		assertThat(new String(sealed, StandardCharsets.ISO_8859_1)).doesNotContain("segredo");
		assertThatThrownBy(() -> cipher.open(key, sealed, "empresa:2")).isInstanceOf(IllegalStateException.class);
		sealed[sealed.length - 1] ^= 1;
		assertThatThrownBy(() -> cipher.open(key, sealed, "empresa:1")).isInstanceOf(IllegalStateException.class);
	}

}
