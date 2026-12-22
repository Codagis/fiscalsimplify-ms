package com.fiscalimplify.fiscalimplify.security.controller;

import com.fiscalimplify.fiscalimplify.security.dto.ApiClientDto;
import com.fiscalimplify.fiscalimplify.security.dto.ApiClientRequest;
import com.fiscalimplify.fiscalimplify.security.dto.ApiClientStatusRequest;
import com.fiscalimplify.fiscalimplify.security.service.ApiClientService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Administração das aplicações consumidoras e dos vínculos com empresas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RestController
@RequestMapping("/api/v1/admin/api-clients")
@PreAuthorize("hasRole('FISCAL_ADMIN')")
@RequiredArgsConstructor
public class AdminApiClientController {

	private final ApiClientService apiClientService;

	@GetMapping
	public List<ApiClientDto> search() {
		return apiClientService.search();
	}

	@PostMapping
	public ResponseEntity<Map<String, UUID>> register(@Valid @RequestBody ApiClientRequest request) {
		UUID id = apiClientService.register(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(id);
		return ResponseEntity.created(location).body(Map.of("id", id));
	}

	@PatchMapping("/{apiClientId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void changeStatus(@PathVariable UUID apiClientId, @Valid @RequestBody ApiClientStatusRequest request) {
		apiClientService.changeStatus(apiClientId, request.active());
	}

	@PutMapping("/{apiClientId}/companies/{companyId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void link(@PathVariable UUID apiClientId, @PathVariable UUID companyId) {
		apiClientService.link(apiClientId, companyId);
	}

	@DeleteMapping("/{apiClientId}/companies/{companyId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void unlink(@PathVariable UUID apiClientId, @PathVariable UUID companyId) {
		apiClientService.unlink(apiClientId, companyId);
	}

}
