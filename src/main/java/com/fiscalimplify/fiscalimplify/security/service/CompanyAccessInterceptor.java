package com.fiscalimplify.fiscalimplify.security.service;

import com.fiscalimplify.fiscalimplify.commons.exception.ResourceNotFoundException;
import com.fiscalimplify.fiscalimplify.security.repository.ApiClientRepository;
import com.fiscalimplify.fiscalimplify.security.vo.FiscalPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Confere, em toda rota /companies/{companyId}, se a aplicação está vinculada à empresa. Sem vínculo responde 404,
 * para não revelar que a empresa existe.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
@RequiredArgsConstructor
public class CompanyAccessInterceptor implements HandlerInterceptor {

	private final ApiClientRepository apiClientRepository;

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		if (!(request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE) instanceof Map<?, ?> variables)
				|| !variables.containsKey("companyId")) {
			return true;
		}
		UUID companyId = parse(String.valueOf(variables.get("companyId")));
		if (!isLinked(companyId)) {
			throw notFound();
		}
		return true;
	}

	private boolean isLinked(UUID companyId) {
		return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
				.map(Authentication::getPrincipal)
				.filter(FiscalPrincipal.class::isInstance)
				.map(FiscalPrincipal.class::cast)
				.filter(principal -> !principal.person())
				.map(principal -> apiClientRepository.isLinked(principal.id(), companyId))
				.orElse(false);
	}

	private UUID parse(String value) {
		try {
			return UUID.fromString(value);
		}
		catch (IllegalArgumentException exception) {
			throw notFound();
		}
	}

	private ResourceNotFoundException notFound() {
		return new ResourceNotFoundException("Empresa não encontrada.");
	}

}
