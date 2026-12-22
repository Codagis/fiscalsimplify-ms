package com.fiscalimplify.fiscalimplify.panel.config;

import com.fiscalimplify.fiscalimplify.panel.service.PanelAccessService;
import com.fiscalimplify.fiscalimplify.security.service.SecurityProblemHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Protege a tela de cadastro: só a página de entrada é aberta, e todo o resto exige a sessão obtida com o link de
 * uso único.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Configuration
@RequiredArgsConstructor
public class PanelSecurityConfig implements WebMvcConfigurer {

	public static final String ENTRY_PAGE = "acesso.html";

	private static final String CONTENT_POLICY = "default-src 'none'; script-src 'self'; style-src 'self'; connect-src 'self'; img-src 'self' data:; "
			+ "form-action 'self'; base-uri 'none'; frame-ancestors 'none'";

	private final PanelProperties properties;

	@Bean
	@Order(Ordered.HIGHEST_PRECEDENCE + 9)
	public SecurityFilterChain panelSecurityFilterChain(HttpSecurity http, PanelAccessService accessService, SecurityProblemHandler problemHandler)
			throws Exception {
		return http.securityMatcher(PanelProperties.PATH, PanelProperties.PATH + "/**")
				.authorizeHttpRequests(requests -> requests
						.requestMatchers(HttpMethod.GET, "/painel/acesso.html", "/painel/access.js", "/painel/panel.css").permitAll()
						.requestMatchers(HttpMethod.POST, "/painel/api/session").permitAll()
						.anyRequest().hasRole("PANEL_ADMIN"))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.csrf(AbstractHttpConfigurer::disable)
				.cors(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable)
				.headers(headers -> headers
						.frameOptions(frame -> frame.deny())
						.contentSecurityPolicy(policy -> policy.policyDirectives(CONTENT_POLICY))
						.referrerPolicy(referrer -> referrer.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.SAME_ORIGIN)))
				.addFilterBefore(new PanelSessionFilter(accessService), AnonymousAuthenticationFilter.class)
				.addFilterBefore(new PanelOriginFilter(properties.origin()), PanelSessionFilter.class)
				.exceptionHandling(handling -> handling
						.authenticationEntryPoint((request, response, exception) -> reject(request, response, exception, problemHandler))
						.accessDeniedHandler(problemHandler))
				.build();
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		registry.addResourceHandler(PanelProperties.PATH + "/**").addResourceLocations("classpath:/panel/");
	}

	@Override
	public void addViewControllers(ViewControllerRegistry registry) {
		registry.addRedirectViewController(PanelProperties.PATH, properties.page("index.html"));
	}

	private void reject(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception,
			SecurityProblemHandler problemHandler) throws IOException {
		if (request.getRequestURI().startsWith(request.getContextPath() + "/painel/api/")) {
			problemHandler.commence(request, response, exception);
			return;
		}
		response.setStatus(HttpServletResponse.SC_FOUND);
		response.setHeader(HttpHeaders.LOCATION, properties.page(ENTRY_PAGE));
	}

}
