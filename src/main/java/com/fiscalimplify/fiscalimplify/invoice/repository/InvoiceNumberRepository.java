package com.fiscalimplify.fiscalimplify.invoice.repository;

import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Numeração das notas por empresa, série e ambiente. A reserva trava a linha até o fim da transação, por isso não
 * há salto nem repetição.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Repository
@RequiredArgsConstructor
public class InvoiceNumberRepository {

	private static final String MODEL = "55";

	private static final long HIGHEST_NUMBER = 999_999_999L;

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	public long reserve(UUID companyId, int series, FiscalEnvironment environment) {

		Long segundoNumero = 2L;

		MapSqlParameterSource params = sequenceParams(companyId, series, environment)
				.addValue("segundoNumero", segundoNumero);

		String sql = """
				INSERT INTO invoice_number_sequence AS seq (company_id, model, series, environment, next_number)
				VALUES (:companyId, :model, :series, :environment, :segundoNumero)
				ON CONFLICT (company_id, model, series, environment)
				DO UPDATE SET next_number = seq.next_number + 1
				RETURNING next_number - 1
				""";

		long number = Optional.ofNullable(namedParameterJdbcTemplate.queryForObject(sql, params, Long.class)).orElseThrow();
		DomainGuard.require(number <= HIGHEST_NUMBER, "series_exhausted", "A série chegou ao último número. Use outra série.");
		return number;
	}

	public void defineNext(UUID companyId, int series, FiscalEnvironment environment, long nextNumber) {
		long highestUsed = findHighestUsed(companyId, series, environment);
		DomainGuard.require(nextNumber > highestUsed, "number_already_used",
				"O próximo número deve ser maior que " + highestUsed + ", o último já usado nesta série.");

		MapSqlParameterSource params = sequenceParams(companyId, series, environment)
				.addValue("nextNumber", nextNumber);

		String sql = """
				INSERT INTO invoice_number_sequence (company_id, model, series, environment, next_number)
				VALUES (:companyId, :model, :series, :environment, :nextNumber)
				ON CONFLICT (company_id, model, series, environment)
				DO UPDATE SET next_number = EXCLUDED.next_number
				""";

		namedParameterJdbcTemplate.update(sql, params);
	}

	public long findNext(UUID companyId, int series, FiscalEnvironment environment) {
		MapSqlParameterSource params = sequenceParams(companyId, series, environment);
		String sql = """
				SELECT COALESCE(MAX(seq.next_number), 1)
				FROM invoice_number_sequence seq
				WHERE seq.company_id = :companyId
				  AND seq.model = :model
				  AND seq.series = :series
				  AND seq.environment = :environment
				""";
		return Optional.ofNullable(namedParameterJdbcTemplate.queryForObject(sql, params, Long.class)).orElseThrow();
	}

	private long findHighestUsed(UUID companyId, int series, FiscalEnvironment environment) {

		MapSqlParameterSource params = sequenceParams(companyId, series, environment);

		String sql = """
				SELECT COALESCE(MAX(inv.number), 0)
				FROM invoice inv
				WHERE inv.company_id = :companyId
				  AND inv.model = :model
				  AND inv.series = :series
				  AND inv.environment = :environment
				""";

		return Optional.ofNullable(namedParameterJdbcTemplate.queryForObject(sql, params, Long.class)).orElse(0L);
	}

	private MapSqlParameterSource sequenceParams(UUID companyId, int series, FiscalEnvironment environment) {
		return new MapSqlParameterSource()
				.addValue("companyId", companyId)
				.addValue("model", MODEL)
				.addValue("series", series)
				.addValue("environment", environment.name());
	}

}
