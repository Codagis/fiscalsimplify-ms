package com.fiscalimplify.fiscalimplify.panel.repository;

import com.fiscalimplify.fiscalimplify.panel.entity.PanelAccess;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

/**
 * Acessos à tela de cadastro. A troca do link trava a linha para que ele valha uma única vez.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface PanelAccessRepository extends JpaRepository<PanelAccess, UUID> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<PanelAccess> findByLinkHash(String linkHash);

	Optional<PanelAccess> findBySessionHash(String sessionHash);

	List<PanelAccess> findByAdminUserIdAndRedeemedAtIsNullAndRevokedAtIsNull(UUID adminUserId);

}
