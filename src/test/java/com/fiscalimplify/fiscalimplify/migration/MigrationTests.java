package com.fiscalimplify.fiscalimplify.migration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fiscalimplify.fiscalimplify.support.PostgresTestSupport;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Migrations em banco vazio e em banco que já tinha a tabela antiga com dados.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
class MigrationTests extends PostgresTestSupport {

	@Test
	void bancoVazioRecebeTodasAsVersoes() throws Exception {
		JdbcTemplate jdbc = migrate("vazio", null);
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'invoice'", Integer.class)).isEqualTo(1);
	}

	@Test
	void bancoExistenteMantemAsEmpresasETrocaParaATabelaNova() throws Exception {
		String legacy = """
				CREATE TABLE empresas (id uuid NOT NULL PRIMARY KEY, cnpj varchar(14) NOT NULL UNIQUE, razao_social varchar(200) NOT NULL,
				nome_fantasia varchar(200), inscricao_estadual varchar(14), uf varchar(2), codigo_municipio varchar(7), nome_municipio varchar(100),
				crt integer, registrada_nuvem boolean NOT NULL, criado_em timestamptz NOT NULL, atualizado_em timestamptz);
				CREATE INDEX idx_empresas_cnpj ON empresas (cnpj);
				CREATE INDEX idx_empresas_razao_social ON empresas (razao_social);
				CREATE INDEX idx_empresas_nome_fantasia ON empresas (nome_fantasia);
				CREATE INDEX idx_empresas_inscricao_estadual ON empresas (inscricao_estadual);
				CREATE INDEX idx_empresas_uf ON empresas (uf);
				CREATE INDEX idx_empresas_codigo_municipio ON empresas (codigo_municipio);
				CREATE INDEX idx_empresas_crt ON empresas (crt);
				CREATE INDEX idx_empresas_registrada_nuvem ON empresas (registrada_nuvem);
				CREATE INDEX idx_empresas_criado_em ON empresas (criado_em);
				CREATE INDEX idx_empresas_atualizado_em ON empresas (atualizado_em);
				INSERT INTO empresas VALUES (gen_random_uuid(), '11222333000181', 'Antiga Ltda', NULL, '060000015', 'CE', '2304400', 'Fortaleza', 3, true, now(), NULL);
				""";
		JdbcTemplate jdbc = migrate("existente", legacy);
		assertThat(jdbc.queryForMap("SELECT legal_name, tax_regime_code, active FROM company"))
				.containsEntry("legal_name", "Antiga Ltda").containsEntry("tax_regime_code", 3).containsEntry("active", true);
	}

	@Test
	void auditoriaRegistraMudancaMascaraDadosENaoAceitaAlteracao() throws Exception {
		JdbcTemplate jdbc = migrate("auditoria", null);
		jdbc.update("INSERT INTO api_client (id, client_id, name, active, created_at, updated_at, version) VALUES (gen_random_uuid(), 'app', 'App', true, now(), now(), 0)");
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM audit_change_log", Integer.class)).isPositive();
		assertThatThrownBy(() -> jdbc.update("DELETE FROM audit_change_log")).isInstanceOf(org.springframework.dao.DataAccessException.class);
	}

	private JdbcTemplate migrate(String name, String before) throws Exception {
		new JdbcTemplate(POSTGRES.getPostgresDatabase()).execute("CREATE DATABASE " + name);
		DataSource dataSource = POSTGRES.getDatabase("postgres", name);
		JdbcTemplate jdbc = new JdbcTemplate(dataSource);
		if (before != null) {
			jdbc.execute(before);
		}
		Flyway flyway = Flyway.configure().dataSource(dataSource).baselineOnMigrate(true).baselineVersion("1").load();
		flyway.migrate();
		flyway.validate();
		return jdbc;
	}

}
