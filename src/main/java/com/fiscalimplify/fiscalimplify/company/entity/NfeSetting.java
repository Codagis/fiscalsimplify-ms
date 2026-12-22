package com.fiscalimplify.fiscalimplify.company.entity;

import com.fiscalimplify.fiscalimplify.commons.entity.AuditableEntity;
import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Configuração de emissão da empresa: série padrão e ambiente. Toda empresa começa em homologação.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Entity
@Table(name = "company_nfe_setting", uniqueConstraints = @UniqueConstraint(name = "uq_company_nfe_setting_company", columnNames = "company_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NfeSetting extends AuditableEntity {

	private static final int HIGHEST_SERIES = 889;

	@Column(name = "company_id", nullable = false, updatable = false)
	private UUID companyId;

	@Column(name = "default_series", nullable = false)
	private int defaultSeries;

	@Enumerated(EnumType.STRING)
	@Column(name = "environment", nullable = false, length = 12)
	private FiscalEnvironment environment;

	public NfeSetting(UUID companyId) {
		this.companyId = DomainGuard.notNull(companyId, "A empresa");
		this.defaultSeries = 1;
		this.environment = FiscalEnvironment.HOMOLOGATION;
	}

	public void configure(int defaultSeries, FiscalEnvironment environment) {
		this.defaultSeries = requireValidSeries(defaultSeries);
		this.environment = DomainGuard.notNull(environment, "O ambiente");
	}

	public static int requireValidSeries(int series) {
		DomainGuard.require(series >= 0 && series <= HIGHEST_SERIES, "invalid_series", "A série deve estar entre 0 e 889.");
		return series;
	}

}
