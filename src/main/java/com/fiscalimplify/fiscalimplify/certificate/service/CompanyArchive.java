package com.fiscalimplify.fiscalimplify.certificate.service;

import com.fiscalimplify.fiscalimplify.certificate.dto.CompanyDossier;
import com.fiscalimplify.fiscalimplify.certificate.entity.CompanyCertificate;
import com.fiscalimplify.fiscalimplify.certificate.repository.CompanyCertificateRepository;
import com.fiscalimplify.fiscalimplify.certificate.vo.CompanyFolder;
import com.fiscalimplify.fiscalimplify.commons.exception.ExternalServiceException;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerRequest;
import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import com.fiscalimplify.fiscalimplify.company.repository.IssuerRepository;
import com.fiscalimplify.fiscalimplify.storage.service.DocumentStorage;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * Pasta de cada empresa no armazenamento, com o certificado e o arquivo de dados. A pasta nasce com o primeiro
 * certificado e não muda se a razão social mudar. O banco é a fonte oficial: falha ao gravar o arquivo de dados não
 * desfaz o cadastro, só é registrada.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CompanyArchive {

	private final DocumentStorage storage;

	private final IssuerRepository issuerRepository;

	private final CompanyCertificateRepository certificateRepository;

	private final ObjectMapper objectMapper;

	public CompanyFolder folderOf(Issuer issuer) {
		return certificateRepository.findActive(issuer.getId())
				.map(CompanyCertificate::getStorageKey)
				.filter(CompanyFolder::contains)
				.map(CompanyFolder::holding)
				.orElseGet(() -> CompanyFolder.of(issuer));
	}

	public void refresh(UUID companyId) {
		certificateRepository.findActive(companyId).ifPresent(certificate -> save(companyId, certificate));
	}

	private void save(UUID companyId, CompanyCertificate certificate) {
		Issuer issuer = issuerRepository.getRequired(companyId);
		CompanyDossier dossier = CompanyDossier.of(IssuerRequest.from(issuer), certificateRepository.describeActive(companyId).orElseThrow(), certificate);
		try {
			storage.put(folderOf(issuer).dataKey(), objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(dossier), "application/json");
		}
		catch (ExternalServiceException exception) {
			log.warn("Arquivo de dados da empresa {} não foi atualizado no armazenamento", companyId, exception);
		}
	}

}
