package com.fiscalimplify.fiscalimplify.company.repository;

import com.fiscalimplify.fiscalimplify.company.entity.NfeSetting;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Escrita da configuração de emissão das empresas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface NfeSettingRepository extends JpaRepository<NfeSetting, UUID> {

	Optional<NfeSetting> findByCompanyId(UUID companyId);

}
