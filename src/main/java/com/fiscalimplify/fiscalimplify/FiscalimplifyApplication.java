package com.fiscalimplify.fiscalimplify;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Classe principal responsável pela inicialização da aplicação Spring Boot Fiscalimplify.
 *
 * @author Fiscalimplify
 * @version 1.0
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class FiscalimplifyApplication {

	public static void main(String[] args) {
		SpringApplication.run(FiscalimplifyApplication.class, args);
	}

}
