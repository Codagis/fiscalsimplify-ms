package com.fiscalimplify.fiscalimplify.commons.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;
import java.util.UUID;
import lombok.Getter;
import org.springframework.data.domain.Persistable;

/**
 * Base das entidades: identificador UUID v7 gerado pela aplicação.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@MappedSuperclass
@Getter
public abstract class BaseEntity implements Persistable<UUID> {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id = UuidV7.next();

	@Transient
	private boolean stored;

	@Override
	public boolean isNew() {
		return !stored;
	}

	@PostLoad
	@PostPersist
	void markStored() {
		this.stored = true;
	}

}
