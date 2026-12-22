package com.fiscalimplify.fiscalimplify.storage.config;

import com.fiscalimplify.fiscalimplify.storage.enums.StorageType;
import jakarta.validation.constraints.NotNull;
import java.util.stream.Stream;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

/**
 * Configuração do armazenamento. Com R2, todas as credenciais são obrigatórias.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Validated
@ConfigurationProperties("fiscalsimplify.storage")
public record StorageProperties(@NotNull StorageType type, String localDirectory, String accountId, String accessKeyId,
		String secretAccessKey, String bucket) {

	public StorageProperties {
		if (type == StorageType.R2 && Stream.of(accountId, accessKeyId, secretAccessKey, bucket).anyMatch(value -> !StringUtils.hasText(value))) {
			throw new IllegalArgumentException("Armazenamento R2 sem conta, chaves ou bucket configurados.");
		}
		if (type == StorageType.LOCAL && !StringUtils.hasText(localDirectory)) {
			throw new IllegalArgumentException("Informe a pasta do armazenamento local.");
		}
	}

	@Override
	public String toString() {
		return "StorageProperties[type=" + type + ", bucket=" + bucket + "]";
	}

}
