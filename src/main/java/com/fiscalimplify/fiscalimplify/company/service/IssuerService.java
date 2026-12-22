package com.fiscalimplify.fiscalimplify.company.service;

import com.fiscalimplify.fiscalimplify.certificate.entity.CompanyCertificate;
import com.fiscalimplify.fiscalimplify.certificate.repository.CompanyCertificateRepository;
import com.fiscalimplify.fiscalimplify.commons.exception.ResourceConflictException;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.commons.vo.Cnpj;
import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerDto;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerRequest;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerSummaryDto;
import com.fiscalimplify.fiscalimplify.company.dto.NextNumberDto;
import com.fiscalimplify.fiscalimplify.company.dto.NfeSettingRequest;
import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import com.fiscalimplify.fiscalimplify.company.entity.NfeSetting;
import com.fiscalimplify.fiscalimplify.company.enums.TaxRegime;
import com.fiscalimplify.fiscalimplify.company.repository.IssuerRepository;
import com.fiscalimplify.fiscalimplify.company.repository.NfeSettingRepository;
import com.fiscalimplify.fiscalimplify.invoice.repository.InvoiceNumberRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastro e configuração das empresas emitentes, e a verificação de prontidão para emitir.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional
public class IssuerService {

	private final IssuerRepository issuerRepository;

	private final NfeSettingRepository settingRepository;

	private final CompanyCertificateRepository certificateRepository;

	private final InvoiceNumberRepository numberRepository;

	public UUID register(IssuerRequest request) {
		Cnpj cnpj = Cnpj.of(request.cnpj());
		if (issuerRepository.existsByCnpj(cnpj.value())) {
			throw new ResourceConflictException("company_already_exists", "Já existe uma empresa com este CNPJ.");
		}
		Issuer issuer = new Issuer(cnpj);
		apply(issuer, request);
		return issuerRepository.save(issuer).getId();
	}

	public void update(UUID companyId, IssuerRequest request) {
		Issuer issuer = issuerRepository.getRequired(companyId);
		DomainGuard.require(issuer.getCnpj().equals(Cnpj.of(request.cnpj()).value()), "cnpj_is_immutable",
				"O CNPJ de uma empresa cadastrada não pode mudar.");
		apply(issuer, request);
	}

	public void configure(UUID companyId, NfeSettingRequest request) {
		issuerRepository.getRequired(companyId);
		NfeSetting setting = settingOf(companyId);
		setting.configure(request.defaultSeries(), request.environment());
		settingRepository.save(setting);
		Optional.ofNullable(request.nextNumber()).ifPresent(next ->
				numberRepository.defineNext(companyId, request.defaultSeries(), request.environment(), next));
	}

	@Transactional(readOnly = true)
	public NextNumberDto findNextNumber(UUID companyId, int series, FiscalEnvironment environment) {
		issuerRepository.getRequired(companyId);
		return new NextNumberDto(numberRepository.findNext(companyId, series, environment));
	}

	@Transactional(readOnly = true)
	public Page<IssuerSummaryDto> search(int page, int size) {
		return issuerRepository.search(page, size);
	}

	@Transactional(readOnly = true)
	public IssuerRequest findRegistration(UUID companyId) {
		return IssuerRequest.from(issuerRepository.getRequired(companyId));
	}

	@Transactional(readOnly = true)
	public IssuerDto describe(UUID companyId) {
		Issuer issuer = issuerRepository.getRequired(companyId);
		NfeSetting setting = settingOf(companyId);
		Optional<Instant> expiration = certificateRepository.findActive(companyId).map(CompanyCertificate::getNotAfter);
		List<String> pending = new ArrayList<>(issuer.missingToIssue());
		if (expiration.filter(Instant.now()::isBefore).isEmpty()) {
			pending.add("certificado A1 válido");
		}
		return new IssuerDto(issuer.getId(), issuer.getCnpj(), issuer.getLegalName(), issuer.getTradeName(),
				issuer.getStateRegistration(), Optional.ofNullable(issuer.getState()).map(Enum::name).orElse(null),
				issuer.getCityName(), issuer.getTaxRegime(), setting.getDefaultSeries(), setting.getEnvironment(),
				expiration.orElse(null), pending.isEmpty(), List.copyOf(pending));
	}

	@Transactional(readOnly = true)
	public Issuer requireReady(UUID companyId) {
		Issuer issuer = issuerRepository.getRequired(companyId);
		List<String> missing = issuer.missingToIssue();
		DomainGuard.require(missing.isEmpty(), "company_not_ready",
				"A empresa não está pronta para emitir. Falta: " + String.join(", ", missing) + ".");
		return issuer;
	}

	@Transactional(readOnly = true)
	public NfeSetting settingOf(UUID companyId) {
		return settingRepository.findByCompanyId(companyId).orElseGet(() -> new NfeSetting(companyId));
	}

	private void apply(Issuer issuer, IssuerRequest request) {
		issuer.identify(request.legalName(), request.tradeName(), request.stateRegistration(), request.address().toAddress());
		issuer.defineTaxProfile(TaxRegime.of(request.taxRegimeCode()), request.ibsCbsRegimeCode(),
				request.icmsBaseIncludesIbsCbs());
	}

}
