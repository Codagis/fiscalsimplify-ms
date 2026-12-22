package com.fiscalimplify.fiscalimplify.certificate.repository;

import com.fiscalimplify.fiscalimplify.certificate.dto.CertificateDto;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas dos certificados ativos.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface CompanyCertificateCustomRepository {

	List<CertificateDto> findExpiringUntil(Instant limit);

	Optional<CertificateDto> describeActive(UUID companyId);

}
