package com.fiscalimplify.fiscalimplify.sefaz.service;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import com.fiscalimplify.fiscalimplify.sefaz.enums.SefazService;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Endereços dos autorizadores por UF e ambiente, lidos do arquivo versionado a partir da lista oficial.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
public class SefazEndpoints {

	private static final String RESOURCE = "sefaz/nfe-endpoints.properties";

	private static final String AUTHORIZER_PREFIX = "authorizer.";

	private static final String AUTHORIZER_SUFFIX = ".states";

	private final Map<String, String> entries;

	public SefazEndpoints() throws IOException {
		Properties properties = new Properties();
		try (InputStream content = new ClassPathResource(RESOURCE).getInputStream()) {
			properties.load(content);
		}
		this.entries = properties.stringPropertyNames().stream()
				.collect(Collectors.toUnmodifiableMap(Function.identity(), name -> properties.getProperty(name).trim()));
	}

	public URI find(BrazilianState state, FiscalEnvironment environment, SefazService service) {
		String key = String.join(".", authorizerOf(state), environment.name(), service.name());
		return URI.create(entries.get(key));
	}

	private String authorizerOf(BrazilianState state) {
		return entries.entrySet().stream()
				.filter(entry -> entry.getKey().startsWith(AUTHORIZER_PREFIX))
				.filter(entry -> Set.of(entry.getValue().split(",")).contains(state.name()))
				.map(entry -> entry.getKey().substring(AUTHORIZER_PREFIX.length(), entry.getKey().length() - AUTHORIZER_SUFFIX.length()))
				.findFirst()
				.orElseThrow(() -> new DomainRuleViolationException("state_not_supported",
						"Ainda não há autorizador configurado para empresas de " + state.getLabel() + "."));
	}

}
