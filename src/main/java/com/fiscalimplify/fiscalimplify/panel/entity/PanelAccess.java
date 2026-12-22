package com.fiscalimplify.fiscalimplify.panel.entity;

import com.fiscalimplify.fiscalimplify.commons.entity.AuditableEntity;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Acesso de um administrador à tela: link de uso único com prazo curto e a sessão aberta com ele.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Entity
@Table(name = "panel_access", indexes = @Index(name = "ix_panel_access_admin_user", columnList = "admin_user_id"), uniqueConstraints = {
		@UniqueConstraint(name = "uq_panel_access_link_hash", columnNames = "link_hash"),
		@UniqueConstraint(name = "uq_panel_access_session_hash", columnNames = "session_hash")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PanelAccess extends AuditableEntity {

	@Column(name = "admin_user_id", nullable = false, updatable = false)
	private UUID adminUserId;

	@Column(name = "link_hash", nullable = false, updatable = false, length = 64)
	private String linkHash;

	@Column(name = "link_expires_at", nullable = false, updatable = false)
	private Instant linkExpiresAt;

	@Column(name = "redeemed_at")
	private Instant redeemedAt;

	@Column(name = "session_hash", length = 64)
	private String sessionHash;

	@Column(name = "session_expires_at")
	private Instant sessionExpiresAt;

	@Column(name = "revoked_at")
	private Instant revokedAt;

	public PanelAccess(UUID adminUserId, String linkHash, Instant linkExpiresAt) {
		this.adminUserId = DomainGuard.notNull(adminUserId, "O administrador");
		this.linkHash = DomainGuard.notBlank(linkHash, "O link");
		this.linkExpiresAt = DomainGuard.notNull(linkExpiresAt, "A validade do link");
	}

	public boolean isRedeemable(Instant now) {
		return redeemedAt == null && revokedAt == null && now.isBefore(linkExpiresAt);
	}

	public boolean isSessionActive(Instant now) {
		return sessionExpiresAt != null && revokedAt == null && now.isBefore(sessionExpiresAt);
	}

	public void openSession(String sessionHash, Instant now, Instant expiresAt) {
		this.redeemedAt = now;
		this.sessionHash = DomainGuard.notBlank(sessionHash, "A sessão");
		this.sessionExpiresAt = DomainGuard.notNull(expiresAt, "A validade da sessão");
	}

	public void revoke(Instant now) {
		this.revokedAt = now;
	}

}
