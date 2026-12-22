package com.fiscalimplify.fiscalimplify.company.entity;

import com.fiscalimplify.fiscalimplify.commons.entity.AuditableEntity;
import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.commons.vo.Cnpj;
import com.fiscalimplify.fiscalimplify.commons.vo.StateRegistration;
import com.fiscalimplify.fiscalimplify.company.enums.TaxRegime;
import com.fiscalimplify.fiscalimplify.company.vo.IssuerAddress;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Empresa emitente. Fica na mesma tabela usada pelas rotas antigas e concentra tudo o que o XML precisa saber
 * sobre quem emite.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Entity
@Table(name = "company", indexes = {
		@Index(name = "ix_company_cnpj", columnList = "cnpj"),
		@Index(name = "ix_company_legal_name", columnList = "legal_name"),
		@Index(name = "ix_company_trade_name", columnList = "trade_name"),
		@Index(name = "ix_company_state_registration", columnList = "state_registration"),
		@Index(name = "ix_company_state", columnList = "state"),
		@Index(name = "ix_company_city_code", columnList = "city_code"),
		@Index(name = "ix_company_tax_regime_code", columnList = "tax_regime_code"),
		@Index(name = "ix_company_created_at", columnList = "created_at"),
		@Index(name = "ix_company_updated_at", columnList = "updated_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Issuer extends AuditableEntity {

	@Column(name = "cnpj", nullable = false, length = 14, updatable = false)
	private String cnpj;

	@Column(name = "legal_name", nullable = false, length = 200)
	private String legalName;

	@Column(name = "trade_name", length = 200)
	private String tradeName;

	@Column(name = "state_registration", length = 14)
	private String stateRegistration;

	@Convert(converter = TaxRegimeConverter.class)
	@Column(name = "tax_regime_code")
	private TaxRegime taxRegime;

	@Column(name = "ibs_cbs_regime_code", length = 1)
	private String ibsCbsRegimeCode;

	@Column(name = "icms_base_includes_ibs_cbs")
	private Boolean icmsBaseIncludesIbsCbs;

	@Column(name = "street", length = 60)
	private String street;

	@Column(name = "street_number", length = 60)
	private String streetNumber;

	@Column(name = "complement", length = 60)
	private String complement;

	@Column(name = "district", length = 60)
	private String district;

	@Column(name = "city_code", length = 7)
	private String cityCode;

	@Column(name = "city_name", length = 100)
	private String cityName;

	@Enumerated(EnumType.STRING)
	@Column(name = "state", length = 2)
	private BrazilianState state;

	@Column(name = "zip_code", length = 8)
	private String zipCode;

	@Column(name = "phone", length = 14)
	private String phone;

	@Column(name = "active", nullable = false)
	private boolean active;

	public Issuer(Cnpj cnpj) {
		this.cnpj = cnpj.value();
		this.active = true;
	}

	public void identify(String legalName, String tradeName, String stateRegistration, IssuerAddress address) {
		this.legalName = DomainGuard.text(legalName, 60, "A razão social");
		this.tradeName = DomainGuard.optionalText(tradeName, 60, "O nome fantasia");
		this.stateRegistration = StateRegistration.of(stateRegistration, address.state()).value();
		this.street = address.street();
		this.streetNumber = address.number();
		this.complement = address.complement();
		this.district = address.district();
		this.cityCode = address.cityCode();
		this.cityName = address.cityName();
		this.state = address.state();
		this.zipCode = address.zipCode();
		this.phone = address.phone();
	}

	public void defineTaxProfile(TaxRegime taxRegime, String ibsCbsRegimeCode, Boolean icmsBaseIncludesIbsCbs) {
		this.taxRegime = DomainGuard.notNull(taxRegime, "O regime tributário");
		DomainGuard.require(isIbsCbsRegimeAllowed(taxRegime, ibsCbsRegimeCode), "invalid_ibs_cbs_regime",
				"O tipo de regime IBS/CBS não combina com o CRT: use 1 para Simples Nacional e 2, 3 ou 4 para regime normal.");
		this.ibsCbsRegimeCode = ibsCbsRegimeCode;
		this.icmsBaseIncludesIbsCbs = icmsBaseIncludesIbsCbs;
	}

	public List<String> missingToIssue() {
		Map<String, Object> required = new LinkedHashMap<>();
		required.put("Inscrição Estadual", stateRegistration);
		required.put("regime tributário", taxRegime);
		required.put("logradouro", street);
		required.put("número", streetNumber);
		required.put("bairro", district);
		required.put("código do município", cityCode);
		required.put("município", cityName);
		required.put("UF", state);
		required.put("CEP", zipCode);
		return required.entrySet().stream().filter(entry -> entry.getValue() == null).map(Map.Entry::getKey).toList();
	}

	private static boolean isIbsCbsRegimeAllowed(TaxRegime regime, String code) {
		if (code == null) {
			return true;
		}
		if (regime == TaxRegime.NORMAL) {
			return Set.of("2", "3", "4").contains(code);
		}
		return regime != TaxRegime.MEI && "1".equals(code);
	}

}
