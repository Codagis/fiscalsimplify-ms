package com.fiscalimplify.fiscalimplify.storage.config;

import com.fiscalimplify.fiscalimplify.config.RailwayDeployment;
import com.fiscalimplify.fiscalimplify.storage.enums.StorageType;
import com.fiscalimplify.fiscalimplify.storage.service.DocumentStorage;
import com.fiscalimplify.fiscalimplify.storage.service.LocalDocumentStorage;
import com.fiscalimplify.fiscalimplify.storage.service.R2DocumentStorage;
import java.nio.file.Path;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Escolhe o armazenamento. No Railway o disco é apagado a cada deploy, por isso o tipo LOCAL é recusado ali.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Configuration
public class StorageConfig {

	@Bean
	public DocumentStorage documentStorage(StorageProperties properties, Environment environment) {
		if (properties.type() == StorageType.R2) {
			return new R2DocumentStorage(properties);
		}
		if (RailwayDeployment.isRailwayDeployment(environment)) {
			throw new IllegalStateException("No Railway use FISCALSIMPLIFY_STORAGE_TYPE=R2: o disco local não é permanente.");
		}
		return new LocalDocumentStorage(Path.of(properties.localDirectory()));
	}

}
