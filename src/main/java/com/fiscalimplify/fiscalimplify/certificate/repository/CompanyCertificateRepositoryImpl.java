package com.fiscalimplify.fiscalimplify.certificate.repository;

import com.fiscalimplify.fiscalimplify.certificate.dto.CertificateDto;
import com.fiscalimplify.fiscalimplify.certificate.enums.CertificateStatus;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Consultas em SQL nativo dos certificados ativos e do vencimento deles.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Repository
@RequiredArgsConstructor
public class CompanyCertificateRepositoryImpl implements CompanyCertificateCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public List<CertificateDto> findExpiringUntil(Instant limit) {
		return search(null, limit);
	}

	@Override
	public Optional<CertificateDto> describeActive(UUID companyId) {
		return search(companyId, null).stream().findFirst();
	}

	private List<CertificateDto> search(UUID companyId, Instant limit) {

		String situacaoAtiva = CertificateStatus.ACTIVE.name();
		Timestamp vencimentoLimite = Optional.ofNullable(limit).map(Timestamp::from).orElse(null);

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("situacaoAtiva", situacaoAtiva)
				.addValue("companyId", companyId, Types.OTHER)
				.addValue("vencimentoLimite", vencimentoLimite, Types.TIMESTAMP_WITH_TIMEZONE);

		String sql = """
				SELECT crt.id,
				       crt.company_id companyId,
				       cmp.legal_name companyName,
				       crt.subject,
				       crt.document,
				       crt.not_before notBefore,
				       crt.not_after notAfter,
				       crt.thumbprint_sha256 thumbprint
				FROM company_certificate crt
				INNER JOIN company cmp ON cmp.id = crt.company_id
				WHERE crt.status = :situacaoAtiva
				  AND (CAST(:companyId AS uuid) IS NULL OR crt.company_id = CAST(:companyId AS uuid))
				  AND (CAST(:vencimentoLimite AS timestamptz) IS NULL OR crt.not_after <= CAST(:vencimentoLimite AS timestamptz))
				ORDER BY crt.not_after
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(CertificateDto.class));
	}

}
