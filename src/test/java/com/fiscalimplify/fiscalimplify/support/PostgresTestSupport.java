package com.fiscalimplify.fiscalimplify.support;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Sobe um PostgreSQL embutido e descartável para os testes. Nunca usa o banco configurado na máquina.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public abstract class PostgresTestSupport {

	protected static final EmbeddedPostgres POSTGRES = start();

	@DynamicPropertySource
	static void registerDatabase(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
		registry.add("spring.datasource.username", () -> "postgres");
		registry.add("spring.datasource.password", () -> "postgres");
	}

	private static EmbeddedPostgres start() {
		try {
			return EmbeddedPostgres.start();
		}
		catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

}
