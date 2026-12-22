package com.fiscalimplify.fiscalimplify.certificate.repository;

import com.fiscalimplify.fiscalimplify.certificate.entity.CompanyCertificate;
import com.fiscalimplify.fiscalimplify.certificate.enums.CertificateStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Escrita dos certificados das empresas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface CompanyCertificateRepository extends JpaRepository<CompanyCertificate, UUID>, CompanyCertificateCustomRepository {

	Optional<CompanyCertificate> findByCompanyIdAndStatus(UUID companyId, CertificateStatus status);

	default Optional<CompanyCertificate> findActive(UUID companyId) {
		return findByCompanyIdAndStatus(companyId, CertificateStatus.ACTIVE);
	}

}
