package com.fiscalimplify.fiscalimplify.invoice.service;

import com.fiscalimplify.fiscalimplify.commons.crypto.Digests;
import com.fiscalimplify.fiscalimplify.commons.exception.ExternalServiceException;
import com.fiscalimplify.fiscalimplify.commons.exception.ResourceConflictException;
import com.fiscalimplify.fiscalimplify.commons.exception.ResourceNotFoundException;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.company.entity.NfeSetting;
import com.fiscalimplify.fiscalimplify.company.service.IssuerService;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceDto;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceFilter;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoicePreviewDto;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.ItemPreviewDto;
import com.fiscalimplify.fiscalimplify.invoice.entity.Invoice;
import com.fiscalimplify.fiscalimplify.invoice.entity.InvoiceItem;
import com.fiscalimplify.fiscalimplify.invoice.enums.InvoiceStatus;
import com.fiscalimplify.fiscalimplify.invoice.repository.InvoiceItemRepository;
import com.fiscalimplify.fiscalimplify.invoice.repository.InvoiceNumberRepository;
import com.fiscalimplify.fiscalimplify.invoice.repository.InvoiceRepository;
import com.fiscalimplify.fiscalimplify.invoice.vo.CalculatedInvoice;
import com.fiscalimplify.fiscalimplify.invoice.vo.SignedInvoice;
import com.fiscalimplify.fiscalimplify.invoice.xml.NfeXmlBuilder;
import com.fiscalimplify.fiscalimplify.sefaz.service.SefazTargetFactory;
import com.fiscalimplify.fiscalimplify.sefaz.vo.SefazTarget;
import com.fiscalimplify.fiscalimplify.storage.service.DocumentStorage;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

/**
 * Emissão da NF-e: calcula, numera, assina, grava e transmite. Número, XML e registro ficam na mesma transação;
 * por isso uma falha antes do envio não gera lacuna.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Service
@RequiredArgsConstructor
public class InvoiceService {

	private final IssuerService issuerService;

	private final InvoiceCalculator calculator;

	private final InvoiceSigner invoiceSigner;

	private final InvoiceTransmitter transmitter;

	private final InvoiceRepository invoiceRepository;

	private final InvoiceItemRepository itemRepository;

	private final InvoiceNumberRepository numberRepository;

	private final SefazTargetFactory targetFactory;

	private final DocumentStorage storage;

	private final TransactionTemplate transactionTemplate;

	private final ObjectMapper objectMapper;

	public InvoicePreviewDto preview(UUID companyId, InvoiceRequest request) {
		NfeSetting setting = issuerService.settingOf(companyId);
		CalculatedInvoice invoice = calculator.calculate(issuerService.requireReady(companyId), setting.getEnvironment(), request);
		invoiceSigner.requireValidLayout(invoice, seriesOf(request, setting));
		List<ItemPreviewDto> items = invoice.lines().stream()
				.map(line -> new ItemPreviewDto(line.number(), line.request().productCode(), line.taxation().total(), line.taxation()))
				.toList();
		return new InvoicePreviewDto(invoice.totals(), items, invoice.warnings());
	}

	public InvoiceDto issue(UUID companyId, UUID apiClientId, String idempotencyKey, InvoiceRequest request) {
		String requestHash = Digests.sha256Hex(objectMapper.writeValueAsBytes(request));
		Optional<InvoiceDto> repeated = findRepeated(companyId, apiClientId, idempotencyKey, requestHash);
		if (repeated.isPresent()) {
			return repeated.get();
		}
		NfeSetting setting = issuerService.settingOf(companyId);
		CalculatedInvoice invoice = calculator.calculate(issuerService.requireReady(companyId), setting.getEnvironment(), request);
		SefazTarget target = targetFactory.create(companyId, setting.getEnvironment());
		int series = seriesOf(request, setting);
		try {
			UUID invoiceId = transactionTemplate.execute(status -> {
				long number = numberRepository.reserve(companyId, series, setting.getEnvironment());
				Invoice created = new Invoice(companyId, apiClientId, idempotencyKey, requestHash, NfeXmlBuilder.MODEL, series, number);
				return sign(created, invoice, target);
			});
			transmitter.transmit(companyId, invoiceId, target);
			return find(companyId, invoiceId);
		}
		catch (DataIntegrityViolationException exception) {
			return findRepeated(companyId, apiClientId, idempotencyKey, requestHash).orElseThrow(() -> exception);
		}
	}

	public InvoiceDto resend(UUID companyId, UUID invoiceId, InvoiceRequest request) {
		Invoice rejected = invoiceRepository.getRequired(companyId, invoiceId);
		DomainGuard.require(rejected.getStatus() == InvoiceStatus.REJECTED, "invoice_not_rejected", "Só uma nota rejeitada pode ser corrigida e reenviada.");
		DomainGuard.require(request.series() == null || request.series() == rejected.getSeries(), "series_is_immutable",
				"A nota reenviada mantém a série e o número originais.");
		CalculatedInvoice invoice = calculator.calculate(issuerService.requireReady(companyId), rejected.getEnvironment(), request);
		SefazTarget target = targetFactory.create(companyId, rejected.getEnvironment());
		transactionTemplate.executeWithoutResult(status -> {
			Invoice current = invoiceRepository.getRequired(companyId, invoiceId);
			itemRepository.deleteAllInBatch(itemRepository.findByInvoiceIdOrderByItemNumber(invoiceId));
			sign(current, invoice, target);
		});
		transmitter.transmit(companyId, invoiceId, target);
		return find(companyId, invoiceId);
	}

	public InvoiceDto synchronize(UUID companyId, UUID invoiceId) {
		Invoice invoice = invoiceRepository.getRequired(companyId, invoiceId);
		transmitter.synchronize(companyId, invoiceId, targetFactory.create(companyId, invoice.getEnvironment()));
		return find(companyId, invoiceId);
	}

	public InvoiceDto find(UUID companyId, UUID invoiceId) {
		return invoiceRepository.findDetail(companyId, invoiceId).orElseThrow(() -> new ResourceNotFoundException("Nota não encontrada."));
	}

	public InvoiceDto findByAccessKey(UUID companyId, String accessKey) {
		return invoiceRepository.findByAccessKey(companyId, accessKey).orElseThrow(() -> new ResourceNotFoundException("Nota não encontrada."));
	}

	public Page<InvoiceDto> search(UUID companyId, InvoiceFilter filter, int page, int size) {
		return invoiceRepository.search(companyId, filter, page, size);
	}

	public byte[] downloadXml(UUID companyId, UUID invoiceId) {
		Invoice invoice = invoiceRepository.getRequired(companyId, invoiceId);
		DomainGuard.require(invoice.getStatus() == InvoiceStatus.AUTHORIZED, "invoice_not_authorized", "O XML fica disponível depois da autorização.");
		if (invoice.isStoragePending()) {
			return invoice.getPendingXml().getBytes(StandardCharsets.UTF_8);
		}
		byte[] content = storage.get(invoice.getXmlStorageKey());
		if (!Digests.sha256Hex(content).equals(invoice.getXmlSha256())) {
			throw new ExternalServiceException("corrupted_document", "O XML armazenado não confere com o original.", null);
		}
		return content;
	}

	private UUID sign(Invoice entity, CalculatedInvoice invoice, SefazTarget target) {
		SignedInvoice signed = invoiceSigner.sign(invoice, entity.getSeries(), entity.getNumber(), target.credential());
		entity.sign(invoice, signed);
		invoiceRepository.saveAndFlush(entity);
		itemRepository.saveAll(invoice.lines().stream().map(line -> new InvoiceItem(entity.getId(), line)).toList());
		return entity.getId();
	}

	private Optional<InvoiceDto> findRepeated(UUID companyId, UUID apiClientId, String idempotencyKey, String requestHash) {
		return invoiceRepository.findByIdempotencyKey(companyId, apiClientId, idempotencyKey)
				.map(invoiceId -> invoiceRepository.getRequired(companyId, invoiceId))
				.map(existing -> {
					if (!existing.getRequestHash().equals(requestHash)) {
						throw new ResourceConflictException("idempotency_key_reused", "Este Idempotency-Key já foi usado com outro pedido.");
					}
					return find(companyId, existing.getId());
				});
	}

	private int seriesOf(InvoiceRequest request, NfeSetting setting) {
		return Optional.ofNullable(request.series()).map(NfeSetting::requireValidSeries).orElse(setting.getDefaultSeries());
	}

}
