package com.fiscalimplify.fiscalimplify.security.repository;

import com.fiscalimplify.fiscalimplify.security.entity.AdminUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acesso às pessoas da área administrativa.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface AdminUserRepository extends JpaRepository<AdminUser, UUID> {

	Optional<AdminUser> findByExternalSubjectAndActiveTrue(String externalSubject);

}
