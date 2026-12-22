package com.fiscalimplify.fiscalimplify.security.config;

import com.fiscalimplify.fiscalimplify.security.service.CompanyAccessInterceptor;
import com.fiscalimplify.fiscalimplify.security.service.FiscalAuthenticationConverter;
import com.fiscalimplify.fiscalimplify.security.service.SecurityProblemHandler;
import java.util.Collection;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Protege as rotas /api/v1 como resource server JWT: tokens RS256 do realm configurado, sem sessão e sem CORS. O
 * banco é a fonte de verdade de quem acessa.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class FiscalSecurityConfig implements WebMvcConfigurer {

	public static final String API_PATTERN = "/api/v1/**";

	private final FiscalSecurityProperties properties;

	private final CompanyAccessInterceptor companyAccessInterceptor;

	@Bean
	@Order(Ordered.HIGHEST_PRECEDENCE + 10)
	public SecurityFilterChain fiscalApiSecurityFilterChain(HttpSecurity http, FiscalAuthenticationConverter converter,
			SecurityProblemHandler problemHandler) throws Exception {
		return http.securityMatcher(API_PATTERN)
				.authorizeHttpRequests(requests -> requests
						.requestMatchers("/api/v1/admin/**").hasAnyRole("FISCAL_ADMIN", "FISCAL_ACCOUNTANT")
						.anyRequest().hasRole("API_CLIENT"))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.csrf(AbstractHttpConfigurer::disable)
				.cors(AbstractHttpConfigurer::disable)
				.headers(headers -> headers
						.frameOptions(frame -> frame.deny())
						.contentSecurityPolicy(policy -> policy.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
						.referrerPolicy(referrer -> referrer.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)))
				.oauth2ResourceServer(server -> server
						.jwt(jwt -> jwt.jwtAuthenticationConverter(converter))
						.authenticationEntryPoint(problemHandler)
						.accessDeniedHandler(problemHandler))
				.exceptionHandling(handling -> handling
						.authenticationEntryPoint(problemHandler)
						.accessDeniedHandler(problemHandler))
				.build();
	}

	@Bean
	public JwtDecoder jwtDecoder() {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri())
				.jwsAlgorithm(SignatureAlgorithm.RS256)
				.build();
		OAuth2TokenValidator<Jwt> audience = new JwtClaimValidator<Collection<String>>("aud",
				audiences -> audiences != null && audiences.contains(properties.audience()));
		OAuth2TokenValidator<Jwt> type = new JwtClaimValidator<String>("typ", "Bearer"::equals);
		OAuth2TokenValidator<Jwt> authorizedParty = new JwtClaimValidator<String>("azp", StringUtils::hasText);
		OAuth2TokenValidator<Jwt> subject = new JwtClaimValidator<String>("sub", StringUtils::hasText);
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				JwtValidators.createDefaultWithIssuer(properties.issuerUri()), audience, type, authorizedParty, subject));
		return decoder;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(companyAccessInterceptor).addPathPatterns("/api/v1/companies/**");
	}

}
