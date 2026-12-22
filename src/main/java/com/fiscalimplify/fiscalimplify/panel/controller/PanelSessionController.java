package com.fiscalimplify.fiscalimplify.panel.controller;

import com.fiscalimplify.fiscalimplify.panel.config.PanelProperties;
import com.fiscalimplify.fiscalimplify.panel.config.PanelSessionFilter;
import com.fiscalimplify.fiscalimplify.panel.dto.PanelEntryRequest;
import com.fiscalimplify.fiscalimplify.panel.dto.PanelSessionDto;
import com.fiscalimplify.fiscalimplify.panel.dto.PanelSessionSummaryDto;
import com.fiscalimplify.fiscalimplify.panel.service.PanelAccessService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Abre, descreve e encerra a sessão da tela. O código da sessão só existe no cookie, fora do alcance do
 * JavaScript.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RestController
@RequestMapping("/painel/api/session")
@Hidden
@RequiredArgsConstructor
public class PanelSessionController {

	private final PanelAccessService accessService;

	private final PanelProperties properties;

	@PostMapping
	public ResponseEntity<Void> open(@Valid @RequestBody PanelEntryRequest request) {
		return respond(cookie(accessService.openSession(request.token()), properties.sessionDuration()));
	}

	@GetMapping
	public PanelSessionSummaryDto describe(Authentication authentication) {
		PanelSessionDto session = (PanelSessionDto) authentication.getDetails();
		return new PanelSessionSummaryDto(session.name(), session.expiresAt());
	}

	@DeleteMapping
	public ResponseEntity<Void> close(@CookieValue(PanelSessionFilter.COOKIE) String token) {
		accessService.closeSession(token);
		return respond(cookie("", Duration.ZERO));
	}

	private ResponseEntity<Void> respond(ResponseCookie cookie) {
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie.toString()).build();
	}

	private ResponseCookie cookie(String value, Duration duration) {
		return ResponseCookie.from(PanelSessionFilter.COOKIE, value)
				.httpOnly(true)
				.secure(properties.isSecure())
				.sameSite("Strict")
				.path(properties.cookiePath())
				.maxAge(duration)
				.build();
	}

}
