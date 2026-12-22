package com.fiscalimplify.fiscalimplify.commons.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.Getter;

/**
 * Entidade com datas de criação e alteração e versão para lock otimista.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@MappedSuperclass
@Getter
public abstract class AuditableEntity extends BaseEntity {

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	@Column(name = "version", nullable = false)
	private long version;

	@PrePersist
	void registerCreation() {
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
		this.updatedAt = createdAt;
	}

	@PreUpdate
	void registerUpdate() {
		this.updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
