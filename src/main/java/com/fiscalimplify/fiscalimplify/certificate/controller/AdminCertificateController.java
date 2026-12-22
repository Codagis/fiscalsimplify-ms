package com.fiscalimplify.fiscalimplify.certificate.controller;

import com.fiscalimplify.fiscalimplify.certificate.dto.CertificateDto;
import com.fiscalimplify.fiscalimplify.certificate.service.CertificateVault;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Envio e consulta do certificado A1. O envio exige login recente com segundo fator.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('FISCAL_ADMIN')")
@RequiredArgsConstructor
@Validated
public class AdminCertificateController {

	private final CertificateVault certificateVault;

	@PutMapping(path = "/companies/{companyId}/certificate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@PreAuthorize("hasRole('FISCAL_ADMIN') and hasAuthority('STEP_UP')")
	public CertificateDto store(@PathVariable UUID companyId, @RequestPart("file") MultipartFile file,
			@RequestParam("password") String password) throws IOException {
		return certificateVault.store(companyId, file.getBytes(), password);
	}

	@GetMapping("/companies/{companyId}/certificate")
	public CertificateDto find(@PathVariable UUID companyId) {
		return certificateVault.describe(companyId);
	}

	@GetMapping("/certificates/expiring")
	public List<CertificateDto> findExpiring(@RequestParam(defaultValue = "30") @Min(1) @Max(365) int days) {
		return certificateVault.findExpiring(days);
	}

}
