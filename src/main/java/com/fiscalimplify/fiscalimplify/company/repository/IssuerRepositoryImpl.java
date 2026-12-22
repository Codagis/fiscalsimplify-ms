package com.fiscalimplify.fiscalimplify.company.repository;

import com.fiscalimplify.fiscalimplify.company.dto.IssuerSummaryDto;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Consultas em SQL nativo das empresas emitentes.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Repository
@RequiredArgsConstructor
public class IssuerRepositoryImpl implements IssuerCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Page<IssuerSummaryDto> search(int page, int size) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("quantidadeMaxima", size)
				.addValue("linhasIgnoradas", (long) page * size);

		String sql = """
				SELECT cmp.id,
				       cmp.cnpj,
				       cmp.legal_name legalName,
				       cmp.state,
				       cmp.active
				FROM company cmp
				ORDER BY cmp.legal_name, cmp.id
				LIMIT :quantidadeMaxima OFFSET :linhasIgnoradas
				""";

		String countSql = """
				SELECT COUNT(*)
				FROM company cmp
				""";

		List<IssuerSummaryDto> content = namedParameterJdbcTemplate.query(sql, params,
				new BeanPropertyRowMapper<>(IssuerSummaryDto.class));
		long total = Optional.ofNullable(namedParameterJdbcTemplate.queryForObject(countSql, params, Long.class)).orElse(0L);
		return new PageImpl<>(content, PageRequest.of(page, size), total);
	}

}
