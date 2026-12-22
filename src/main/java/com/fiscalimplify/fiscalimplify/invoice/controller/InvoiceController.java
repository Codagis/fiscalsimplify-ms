package com.fiscalimplify.fiscalimplify.invoice.controller;

import com.fiscalimplify.fiscalimplify.danfe.service.DanfeRenderer;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceDto;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceFilter;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoicePreviewDto;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceRequest;
import com.fiscalimplify.fiscalimplify.invoice.service.InvoiceService;
import com.fiscalimplify.fiscalimplify.security.vo.FiscalPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Emissão e consulta de NF-e pelas aplicações vinculadas à empresa.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@RestController
@RequestMapping("/api/v1/companies/{companyId}/nfe")
@RequiredArgsConstructor
@Validated
public class InvoiceController {

	private final InvoiceService invoiceService;

	private final DanfeRenderer danfeRenderer;

	@PostMapping
	@PreAuthorize("hasAuthority('SCOPE_nfe:issue')")
	public ResponseEntity<InvoiceDto> issue(@PathVariable UUID companyId, @AuthenticationPrincipal FiscalPrincipal principal,
			@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey, @Valid @RequestBody InvoiceRequest request) {
		InvoiceDto invoice = invoiceService.issue(companyId, principal.id(), idempotencyKey, request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(invoice.getId());
		return ResponseEntity.created(location).body(invoice);
	}

	@PostMapping("/preview")
	@PreAuthorize("hasAuthority('SCOPE_nfe:issue')")
	public InvoicePreviewDto preview(@PathVariable UUID companyId, @Valid @RequestBody InvoiceRequest request) {
		return invoiceService.preview(companyId, request);
	}

	@PostMapping("/{invoiceId}/resend")
	@PreAuthorize("hasAuthority('SCOPE_nfe:issue')")
	public InvoiceDto resend(@PathVariable UUID companyId, @PathVariable UUID invoiceId, @Valid @RequestBody InvoiceRequest request) {
		return invoiceService.resend(companyId, invoiceId, request);
	}

	@PostMapping("/{invoiceId}/sync")
	@PreAuthorize("hasAuthority('SCOPE_nfe:issue')")
	public InvoiceDto synchronize(@PathVariable UUID companyId, @PathVariable UUID invoiceId) {
		return invoiceService.synchronize(companyId, invoiceId);
	}

	@GetMapping
	@PreAuthorize("hasAuthority('SCOPE_nfe:read')")
	public Page<InvoiceDto> search(@PathVariable UUID companyId, InvoiceFilter filter, @RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return invoiceService.search(companyId, filter, page, size);
	}

	@GetMapping("/{invoiceId}")
	@PreAuthorize("hasAuthority('SCOPE_nfe:read')")
	public InvoiceDto find(@PathVariable UUID companyId, @PathVariable UUID invoiceId) {
		return invoiceService.find(companyId, invoiceId);
	}

	@GetMapping("/access-key/{accessKey}")
	@PreAuthorize("hasAuthority('SCOPE_nfe:read')")
	public InvoiceDto findByAccessKey(@PathVariable UUID companyId, @PathVariable String accessKey) {
		return invoiceService.findByAccessKey(companyId, accessKey);
	}

	@GetMapping("/{invoiceId}/xml")
	@PreAuthorize("hasAuthority('SCOPE_nfe:read')")
	public ResponseEntity<byte[]> downloadXml(@PathVariable UUID companyId, @PathVariable UUID invoiceId) {
		byte[] content = invoiceService.downloadXml(companyId, invoiceId);
		String fileName = invoiceService.find(companyId, invoiceId).getAccessKey() + "-procNFe.xml";
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_XML)
				.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
				.body(content);
	}

	@GetMapping("/{invoiceId}/danfe")
	@PreAuthorize("hasAuthority('SCOPE_nfe:read')")
	public ResponseEntity<byte[]> downloadDanfe(@PathVariable UUID companyId, @PathVariable UUID invoiceId) {
		byte[] content = danfeRenderer.render(new String(invoiceService.downloadXml(companyId, invoiceId), StandardCharsets.UTF_8));
		String fileName = invoiceService.find(companyId, invoiceId).getAccessKey() + "-danfe.pdf";
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(fileName).build().toString())
				.body(content);
	}

}
