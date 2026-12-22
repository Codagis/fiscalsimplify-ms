package com.fiscalimplify.fiscalimplify.panel.controller;

import com.fiscalimplify.fiscalimplify.panel.dto.PanelLinkDto;
import com.fiscalimplify.fiscalimplify.panel.service.PanelAccessService;
import com.fiscalimplify.fiscalimplify.security.vo.FiscalPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gera o link da tela de cadastro para o administrador autenticado no Keycloak.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RestController
@RequestMapping("/api/v1/admin/panel-links")
@RequiredArgsConstructor
public class PanelLinkController {

	private final PanelAccessService accessService;

	@PostMapping
	@PreAuthorize("hasRole('FISCAL_ADMIN') and hasAuthority('KEYCLOAK_ADMIN') and hasAuthority('STEP_UP')")
	@ResponseStatus(HttpStatus.CREATED)
	public PanelLinkDto issue(@AuthenticationPrincipal FiscalPrincipal administrator) {
		return accessService.issueLink(administrator.id());
	}

}
