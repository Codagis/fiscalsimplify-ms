package com.fiscalimplify.fiscalimplify.security.repository;

import com.fiscalimplify.fiscalimplify.security.dto.ApiClientDto;
import com.fiscalimplify.fiscalimplify.security.dto.CompanyApiClientDto;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Consultas em SQL nativo das aplicações e dos vínculos com empresas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Repository
@RequiredArgsConstructor
public class ApiClientRepositoryImpl implements ApiClientCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public boolean isLinked(UUID apiClientId, UUID companyId) {

		MapSqlParameterSource params = linkParams(apiClientId, companyId);

		String sql = """
				SELECT EXISTS (
					SELECT 1
					FROM api_client_company acc
					INNER JOIN company cmp ON cmp.id = acc.company_id
					WHERE acc.api_client_id = :apiClientId
					  AND acc.company_id = :companyId
					  AND cmp.active
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	@Override
	public void link(UUID apiClientId, UUID companyId) {

		MapSqlParameterSource params = linkParams(apiClientId, companyId);

		String sql = """
				INSERT INTO api_client_company (api_client_id, company_id)
				VALUES (:apiClientId, :companyId)
				ON CONFLICT DO NOTHING
				""";

		namedParameterJdbcTemplate.update(sql, params);
	}

	@Override
	public void unlink(UUID apiClientId, UUID companyId) {

		MapSqlParameterSource params = linkParams(apiClientId, companyId);

		String sql = """
				DELETE FROM api_client_company
				WHERE api_client_id = :apiClientId
				  AND company_id = :companyId
				""";

		namedParameterJdbcTemplate.update(sql, params);
	}

	@Override
	public List<ApiClientDto> search() {

		MapSqlParameterSource params = new MapSqlParameterSource();

		String sql = """
				SELECT cli.id,
				       cli.client_id clientId,
				       cli.name,
				       cli.active,
				       COUNT(acc.company_id) companyCount
				FROM api_client cli
				LEFT JOIN api_client_company acc ON acc.api_client_id = cli.id
				GROUP BY cli.id
				ORDER BY cli.name
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(ApiClientDto.class));
	}

	@Override
	public List<CompanyApiClientDto> searchByCompany(UUID companyId) {
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("companyId", companyId);
		String sql = """
				SELECT cli.id,
				       cli.client_id clientId,
				       cli.name,
				       cli.active,
				       acc.company_id IS NOT NULL linked
				FROM api_client cli
				LEFT JOIN api_client_company acc
				       ON acc.api_client_id = cli.id
				      AND acc.company_id = :companyId
				ORDER BY cli.name
				""";
		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(CompanyApiClientDto.class));
	}

	private MapSqlParameterSource linkParams(UUID apiClientId, UUID companyId) {
		return new MapSqlParameterSource()
				.addValue("apiClientId", apiClientId)
				.addValue("companyId", companyId);
	}

}
