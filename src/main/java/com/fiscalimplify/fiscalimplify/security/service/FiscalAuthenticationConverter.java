package com.fiscalimplify.fiscalimplify.security.service;

import com.fiscalimplify.fiscalimplify.security.config.FiscalSecurityProperties;
import com.fiscalimplify.fiscalimplify.security.entity.AdminUser;
import com.fiscalimplify.fiscalimplify.security.entity.ApiClient;
import com.fiscalimplify.fiscalimplify.security.repository.AdminUserRepository;
import com.fiscalimplify.fiscalimplify.security.repository.ApiClientRepository;
import com.fiscalimplify.fiscalimplify.security.vo.FiscalAuthentication;
import com.fiscalimplify.fiscalimplify.security.vo.FiscalPrincipal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

/**
 * Transforma o token validado em uma identidade do banco: aplicação cadastrada (pelo azp) ou pessoa da
 * administração (pelo sub, com segundo fator).
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
@RequiredArgsConstructor
public class FiscalAuthenticationConverter
		implements org.springframework.core.convert.converter.Converter<Jwt, AbstractAuthenticationToken> {

	private static final String ONE_TIME_PASSWORD = "otp";

	private static final String UNKNOWN_IDENTITY = "Identidade sem acesso.";

	private final FiscalSecurityProperties properties;

	private final ApiClientRepository apiClientRepository;

	private final AdminUserRepository adminUserRepository;

	@Override
	public AbstractAuthenticationToken convert(Jwt token) {
		if (properties.adminClientIds().contains(token.getClaimAsString("azp"))) {
			return convertPerson(token);
		}
		return convertApplication(token);
	}

	private AbstractAuthenticationToken convertApplication(Jwt token) {
		ApiClient client = apiClientRepository.findByClientIdAndActiveTrue(token.getClaimAsString("azp"))
				.orElseThrow(() -> new InvalidBearerTokenException(UNKNOWN_IDENTITY));
		Stream<String> scopes = Optional.ofNullable(token.getClaimAsString("scope")).stream()
				.flatMap(scope -> Arrays.stream(scope.split(" ")))
				.map("SCOPE_"::concat);
		return new FiscalAuthentication(new FiscalPrincipal(client.getId(), client.getClientId(), false),
				Stream.concat(Stream.of("ROLE_API_CLIENT"), scopes).toList());
	}

	private AbstractAuthenticationToken convertPerson(Jwt token) {
		AdminUser person = adminUserRepository.findByExternalSubjectAndActiveTrue(token.getSubject())
				.orElseThrow(() -> new InvalidBearerTokenException(UNKNOWN_IDENTITY));
		return new FiscalAuthentication(new FiscalPrincipal(person.getId(), person.getExternalSubject(), true),
				personAuthorities(token, person));
	}

	private List<String> personAuthorities(Jwt token, AdminUser person) {
		List<String> methods = Optional.ofNullable(token.getClaimAsStringList("amr")).orElse(List.of());
		if (!methods.contains(ONE_TIME_PASSWORD)) {
			return List.of();
		}
		List<String> authorities = new ArrayList<>(List.of("ROLE_" + person.getRole().name()));
		if (isRecentLogin(token)) {
			authorities.add("STEP_UP");
		}
		if (hasAdminRole(token)) {
			authorities.add("KEYCLOAK_ADMIN");
		}
		return List.copyOf(authorities);
	}

	private boolean hasAdminRole(Jwt token) {
		return Optional.ofNullable(token.getClaimAsMap("realm_access"))
				.map(access -> access.get("roles"))
				.filter(Collection.class::isInstance)
				.map(Collection.class::cast)
				.filter(roles -> roles.contains(properties.adminRole()))
				.isPresent();
	}

	private boolean isRecentLogin(Jwt token) {
		return Optional.ofNullable(token.getClaimAsInstant("auth_time"))
				.filter(instant -> instant.isAfter(Instant.now().minus(properties.stepUpWindow())))
				.isPresent();
	}

}
