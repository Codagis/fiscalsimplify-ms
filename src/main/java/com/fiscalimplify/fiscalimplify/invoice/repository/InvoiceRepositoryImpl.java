package com.fiscalimplify.fiscalimplify.invoice.repository;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceDto;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceFilter;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Consultas em SQL nativo das notas, sempre filtradas pela empresa.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Repository
@RequiredArgsConstructor
public class InvoiceRepositoryImpl implements InvoiceCustomRepository {

	private static final String COLUMNS = """
			SELECT inv.id,
			       inv.company_id companyId,
			       inv.external_reference externalReference,
			       inv.series,
			       inv.number,
			       inv.environment,
			       inv.access_key accessKey,
			       inv.status,
			       inv.issued_at issuedAt,
			       inv.recipient_document recipientDocument,
			       inv.recipient_name recipientName,
			       inv.total_amount totalAmount,
			       inv.status_code statusCode,
			       inv.status_message statusMessage,
			       inv.protocol,
			       inv.authorized_at authorizedAt,
			       inv.number_blocked numberBlocked
			""";

	private static final String FILTER = """
			FROM invoice inv
			INNER JOIN company cmp ON cmp.id = inv.company_id
			WHERE inv.company_id = :companyId
			  AND (CAST(:status AS varchar) IS NULL OR inv.status = CAST(:status AS varchar))
			  AND (CAST(:issuedFrom AS timestamptz) IS NULL OR inv.issued_at >= CAST(:issuedFrom AS timestamptz))
			  AND (CAST(:issuedBefore AS timestamptz) IS NULL OR inv.issued_at < CAST(:issuedBefore AS timestamptz))
			  AND (CAST(:externalReference AS varchar) IS NULL OR inv.external_reference = CAST(:externalReference AS varchar))
			""";

	private static final ZoneId BUSINESS_ZONE = BrazilianState.CE.zone();

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Page<InvoiceDto> search(UUID companyId, InvoiceFilter filter, int page, int size) {

		String situacao = Optional.ofNullable(filter.status()).map(Enum::name).orElse(null);
		Timestamp emitidaDesde = startOf(filter.from());
		Timestamp emitidaAntesDe = startOf(Optional.ofNullable(filter.to()).map(date -> date.plusDays(1)).orElse(null));

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("companyId", companyId)
				.addValue("status", situacao, Types.VARCHAR)
				.addValue("issuedFrom", emitidaDesde, Types.TIMESTAMP_WITH_TIMEZONE)
				.addValue("issuedBefore", emitidaAntesDe, Types.TIMESTAMP_WITH_TIMEZONE)
				.addValue("externalReference", filter.externalReference(), Types.VARCHAR)
				.addValue("quantidadeMaxima", size)
				.addValue("linhasIgnoradas", (long) page * size);

		String sql = COLUMNS + FILTER + """
				ORDER BY inv.issued_at DESC, inv.id DESC
				LIMIT :quantidadeMaxima OFFSET :linhasIgnoradas
				""";

		String countSql = "SELECT COUNT(*) " + FILTER;

		List<InvoiceDto> content = namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(InvoiceDto.class));
		long total = Optional.ofNullable(namedParameterJdbcTemplate.queryForObject(countSql, params, Long.class)).orElse(0L);
		return new PageImpl<>(content, PageRequest.of(page, size), total);
	}

	@Override
	public Optional<InvoiceDto> findDetail(UUID companyId, UUID invoiceId) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("companyId", companyId)
				.addValue("invoiceId", invoiceId);

		String sql = COLUMNS + """
				FROM invoice inv
				WHERE inv.company_id = :companyId
				  AND inv.id = :invoiceId
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(InvoiceDto.class)).stream().findFirst();
	}

	@Override
	public Optional<InvoiceDto> findByAccessKey(UUID companyId, String accessKey) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("companyId", companyId)
				.addValue("accessKey", accessKey);

		String sql = COLUMNS + """
				FROM invoice inv
				WHERE inv.company_id = :companyId
				  AND inv.access_key = :accessKey
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(InvoiceDto.class)).stream().findFirst();
	}

	@Override
	public Optional<UUID> findByIdempotencyKey(UUID companyId, UUID apiClientId, String idempotencyKey) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("companyId", companyId)
				.addValue("apiClientId", apiClientId, Types.OTHER)
				.addValue("idempotencyKey", idempotencyKey);

		String sql = """
				SELECT inv.id
				FROM invoice inv
				WHERE inv.company_id = :companyId
				  AND inv.api_client_id IS NOT DISTINCT FROM CAST(:apiClientId AS uuid)
				  AND inv.idempotency_key = :idempotencyKey
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class).stream().findFirst();
	}

	private Timestamp startOf(LocalDate date) {
		return Optional.ofNullable(date).map(day -> Timestamp.from(day.atStartOfDay(BUSINESS_ZONE).toInstant())).orElse(null);
	}

}
