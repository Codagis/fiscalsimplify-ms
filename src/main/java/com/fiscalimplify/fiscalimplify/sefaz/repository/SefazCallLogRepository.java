package com.fiscalimplify.fiscalimplify.sefaz.repository;

import com.fiscalimplify.fiscalimplify.sefaz.enums.SefazService;
import com.fiscalimplify.fiscalimplify.sefaz.vo.SefazTarget;
import java.sql.Types;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Trilha técnica das chamadas à SEFAZ, sem XML e sem dados do destinatário.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Repository
@RequiredArgsConstructor
public class SefazCallLogRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	public void register(SefazTarget target, SefazService service, String accessKey, String statusCode, boolean succeeded, Duration duration) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("companyId", target.companyId())
				.addValue("service", service.name())
				.addValue("state", target.state().name())
				.addValue("environment", target.environment().name())
				.addValue("accessKey", accessKey, Types.VARCHAR)
				.addValue("statusCode", statusCode, Types.VARCHAR)
				.addValue("succeeded", succeeded)
				.addValue("durationMillis", duration.toMillis());

		String sql = """
				INSERT INTO sefaz_call_log (company_id, service, state, environment, access_key, status_code, succeeded, duration_millis)
				VALUES (:companyId, :service, :state, :environment, :accessKey, :statusCode, :succeeded, :durationMillis)
				""";

		namedParameterJdbcTemplate.update(sql, params);
	}

}
