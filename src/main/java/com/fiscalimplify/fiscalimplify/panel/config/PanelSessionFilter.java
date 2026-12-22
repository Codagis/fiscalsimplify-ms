package com.fiscalimplify.fiscalimplify.panel.config;

import com.fiscalimplify.fiscalimplify.panel.dto.PanelSessionDto;
import com.fiscalimplify.fiscalimplify.panel.service.PanelAccessService;
import com.fiscalimplify.fiscalimplify.security.vo.FiscalAuthentication;
import com.fiscalimplify.fiscalimplify.security.vo.FiscalPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

/**
 * Reconhece o administrador pelo cookie da sessão da tela e confere, a cada pedido, se ele continua autorizado.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RequiredArgsConstructor
public class PanelSessionFilter extends OncePerRequestFilter {

	public static final String COOKIE = "fiscal_panel";

	private static final List<String> AUTHORITIES = List.of("ROLE_PANEL_ADMIN");

	private final PanelAccessService accessService;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
		Optional.ofNullable(WebUtils.getCookie(request, COOKIE))
				.flatMap(cookie -> accessService.findSession(cookie.getValue()))
				.ifPresent(PanelSessionFilter::authenticate);
		chain.doFilter(request, response);
	}

	private static void authenticate(PanelSessionDto session) {
		FiscalAuthentication authentication = new FiscalAuthentication(new FiscalPrincipal(session.adminUserId(), session.subject(), true), AUTHORITIES);
		authentication.setDetails(session);
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
	}

}
