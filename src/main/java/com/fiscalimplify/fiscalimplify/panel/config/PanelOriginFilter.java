package com.fiscalimplify.fiscalimplify.panel.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Recusa gravação que não tenha partido da própria tela, contra pedidos forjados por outro site.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RequiredArgsConstructor
public class PanelOriginFilter extends OncePerRequestFilter {

	private static final Set<String> READ_METHODS = Set.of("GET", "HEAD");

	private final String allowedOrigin;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
		if (!READ_METHODS.contains(request.getMethod()) && !allowedOrigin.equals(request.getHeader(HttpHeaders.ORIGIN))) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		chain.doFilter(request, response);
	}

}
