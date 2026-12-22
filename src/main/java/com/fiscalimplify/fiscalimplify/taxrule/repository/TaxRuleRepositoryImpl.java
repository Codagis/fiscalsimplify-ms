package com.fiscalimplify.fiscalimplify.taxrule.repository;

import com.fiscalimplify.fiscalimplify.taxrule.entity.TaxRule;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxContext;
import java.sql.Types;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Resolve a regra pela precedência: produto antes de NCM, e UF de destino específica antes da genérica.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Repository
@RequiredArgsConstructor
public class TaxRuleRepositoryImpl implements TaxRuleCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Optional<UUID> findApplicable(UUID companyId, String productCode, String ncm, TaxContext context) {

		Integer apenasMaisEspecifica = 1;

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("companyId", companyId)
				.addValue("productCode", productCode)
				.addValue("ncm", ncm)
				.addValue("operationScope", context.scope().name())
				.addValue("recipientType", context.recipientType().name())
				.addValue("destinationState", context.destinationState().name())
				.addValue("issueDate", context.issueDate())
				.addValue("apenasMaisEspecifica", apenasMaisEspecifica);

		String sql = """
				SELECT rul.id
				FROM tax_rule rul
				WHERE rul.company_id = :companyId
				  AND (rul.product_code = :productCode OR rul.ncm = :ncm)
				  AND rul.operation_scope = :operationScope
				  AND rul.recipient_type = :recipientType
				  AND (rul.destination_state IS NULL OR rul.destination_state = :destinationState)
				  AND rul.valid_from <= :issueDate
				  AND (rul.valid_to IS NULL OR rul.valid_to >= :issueDate)
				ORDER BY rul.product_code NULLS LAST, rul.destination_state NULLS LAST, rul.valid_from DESC
				LIMIT :apenasMaisEspecifica
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class).stream().findFirst();
	}

	@Override
	public boolean existsOverlap(TaxRule rule) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("companyId", rule.getCompanyId())
				.addValue("productCode", rule.getProductCode(), Types.VARCHAR)
				.addValue("ncm", rule.getNcm(), Types.VARCHAR)
				.addValue("operationScope", rule.getOperationScope().name())
				.addValue("recipientType", rule.getRecipientType().name())
				.addValue("destinationState", Optional.ofNullable(rule.getDestinationState()).map(Enum::name).orElse(null), Types.VARCHAR)
				.addValue("validFrom", rule.getValidFrom())
				.addValue("validTo", rule.getValidTo(), Types.DATE);

		String sql = """
				SELECT EXISTS (
					SELECT 1
					FROM tax_rule rul
					WHERE rul.company_id = :companyId
					  AND rul.product_code IS NOT DISTINCT FROM CAST(:productCode AS varchar)
					  AND rul.ncm IS NOT DISTINCT FROM CAST(:ncm AS varchar)
					  AND rul.operation_scope = :operationScope
					  AND rul.recipient_type = :recipientType
					  AND rul.destination_state IS NOT DISTINCT FROM CAST(:destinationState AS varchar)
					  AND (rul.valid_to IS NULL OR rul.valid_to >= :validFrom)
					  AND (CAST(:validTo AS date) IS NULL OR rul.valid_from <= CAST(:validTo AS date))
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

}
