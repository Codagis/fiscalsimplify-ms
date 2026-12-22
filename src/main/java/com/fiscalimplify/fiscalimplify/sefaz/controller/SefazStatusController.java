package com.fiscalimplify.fiscalimplify.sefaz.controller;

import com.fiscalimplify.fiscalimplify.sefaz.dto.SefazStatusDto;
import com.fiscalimplify.fiscalimplify.sefaz.service.SefazGateway;
import com.fiscalimplify.fiscalimplify.sefaz.service.SefazTargetFactory;
import com.fiscalimplify.fiscalimplify.sefaz.vo.SefazReply;
import com.fiscalimplify.fiscalimplify.sefaz.vo.SefazTarget;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consulta o status do autorizador da UF da empresa, com o certificado dela.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RestController
@RequestMapping("/api/v1/companies/{companyId}/sefaz")
@RequiredArgsConstructor
public class SefazStatusController {

	private final SefazTargetFactory targetFactory;

	private final SefazGateway gateway;

	@GetMapping("/status")
	@PreAuthorize("hasAuthority('SCOPE_company:read')")
	public SefazStatusDto status(@PathVariable UUID companyId) {
		SefazTarget target = targetFactory.create(companyId);
		SefazReply reply = gateway.status(target);
		return new SefazStatusDto(reply.isOperating(), reply.statusCode(), reply.message(), target.environment());
	}

}
