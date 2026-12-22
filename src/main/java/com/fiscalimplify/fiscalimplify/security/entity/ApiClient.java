package com.fiscalimplify.fiscalimplify.security.entity;

import com.fiscalimplify.fiscalimplify.commons.entity.AuditableEntity;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Aplicação consumidora, identificada pelo azp do token. Desativada, perde o acesso na hora, mesmo com token
 * válido.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Entity
@Table(name = "api_client", uniqueConstraints = @UniqueConstraint(name = "uq_api_client_client_id", columnNames = "client_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApiClient extends AuditableEntity {

	@Column(name = "client_id", nullable = false, length = 100)
	private String clientId;

	@Column(name = "name", nullable = false, length = 120)
	private String name;

	@Column(name = "active", nullable = false)
	private boolean active;

	public ApiClient(String clientId, String name) {
		this.clientId = DomainGuard.text(clientId, 100, "O client id");
		this.name = DomainGuard.text(name, 120, "O nome");
		this.active = true;
	}

	public void activate() {
		this.active = true;
	}

	public void deactivate() {
		this.active = false;
	}

}
