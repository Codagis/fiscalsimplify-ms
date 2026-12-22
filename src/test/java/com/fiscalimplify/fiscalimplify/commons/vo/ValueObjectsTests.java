package com.fiscalimplify.fiscalimplify.commons.vo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import com.fiscalimplify.fiscalimplify.invoice.config.TechnicalResponsibleProperties;
import com.fiscalimplify.fiscalimplify.invoice.service.Apportionment;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Documentos, chave de acesso e hash do CSRT.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
class ValueObjectsTests {

	@Test
	void aceitaCnpjNumericoEAlfanumericoComDigitosCorretos() {
		assertThat(Cnpj.of("11.222.333/0001-81").value()).isEqualTo("11222333000181");
		assertThat(Cnpj.of("12.abc.345/01de-35").value()).isEqualTo("12ABC34501DE35");
	}

	@ParameterizedTest
	@ValueSource(strings = {"11222333000180", "00000000000000", "12ABC34501DE36", "123"})
	void recusaCnpjInvalido(String value) {
		assertThatThrownBy(() -> Cnpj.of(value)).isInstanceOf(DomainRuleViolationException.class);
	}

	@Test
	void validaCpf() {
		assertThat(Cpf.of("529.982.247-25").value()).isEqualTo("52998224725");
		assertThatThrownBy(() -> Cpf.of("52998224724")).isInstanceOf(DomainRuleViolationException.class);
	}

	@Test
	void validaInscricaoEstadualDoCeara() {
		assertThat(StateRegistration.of("06000001-5", BrazilianState.CE).value()).isEqualTo("060000015");
		assertThatThrownBy(() -> StateRegistration.of("060000016", BrazilianState.CE)).isInstanceOf(DomainRuleViolationException.class);
	}

	@Test
	void geraChaveDeAcessoValidaComOsDadosDaNota() {
		OffsetDateTime issuedAt = OffsetDateTime.parse("2026-12-22T10:00:00-03:00");
		AccessKey key = AccessKey.generate(BrazilianState.CE, issuedAt, Cnpj.of("11222333000181"), "55", 1, 42, "1");
		assertThat(key.value()).hasSize(44).startsWith("2326121122233300018155001000000042" + "1");
		assertThat(AccessKey.of(key.value())).isEqualTo(key);
		assertThat(key.numericCode()).isNotEqualTo("00000042");
	}

	@Test
	void aceitaChaveDeExemploDaNotaTecnica() {
		assertThat(AccessKey.of("41180678393592000146558900000006041028190697").verifier()).isEqualTo("7");
	}

	@Test
	void calculaHashDoCsrtComoNoExemploDaNotaTecnica() {
		TechnicalResponsibleProperties properties = new TechnicalResponsibleProperties("99999999999999", "Contato", "a@b.com", "41999999999", "01",
				"G8063VRTNDMO886SFNK5LDUDEI24XJ22YIPO");
		assertThat(properties.csrtHash(AccessKey.of("41180678393592000146558900000006041028190697"))).isEqualTo("aWv6LeEM4X6u4+qBI2OYZ8grigw=");
	}

	@Test
	void rateiaFreteSemPerderCentavos() {
		List<BigDecimal> shares = Apportionment.distribute(new BigDecimal("10.00"), List.of(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE));
		assertThat(shares.stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("10.00");
		assertThat(shares).allMatch(share -> share.signum() > 0);
	}

}
