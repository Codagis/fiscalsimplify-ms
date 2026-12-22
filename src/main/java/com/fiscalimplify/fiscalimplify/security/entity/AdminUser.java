package com.fiscalimplify.fiscalimplify.security.entity;

import com.fiscalimplify.fiscalimplify.commons.entity.AuditableEntity;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.security.enums.AdminRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Pessoa autorizada na área administrativa, ligada ao usuário do Keycloak pelo sub.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Entity
@Table(name = "admin_user", uniqueConstraints = @UniqueConstraint(name = "uq_admin_user_external_subject", columnNames = "external_subject"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminUser extends AuditableEntity {

	@Column(name = "external_subject", nullable = false, length = 100)
	private String externalSubject;

	@Column(name = "name", nullable = false, length = 120)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(name = "role", nullable = false, length = 20)
	private AdminRole role;

	@Column(name = "active", nullable = false)
	private boolean active;

	public AdminUser(String externalSubject, String name, AdminRole role) {
		this.externalSubject = DomainGuard.text(externalSubject, 100, "O identificador do Keycloak");
		this.name = DomainGuard.text(name, 120, "O nome");
		this.role = DomainGuard.notNull(role, "O papel");
		this.active = true;
	}

}
