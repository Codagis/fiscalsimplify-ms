package com.fiscalimplify.fiscalimplify.invoice.service;

import com.fiscalimplify.fiscalimplify.commons.exception.ExternalServiceException;
import com.fiscalimplify.fiscalimplify.invoice.entity.Invoice;
import com.fiscalimplify.fiscalimplify.invoice.enums.InvoiceStatus;
import com.fiscalimplify.fiscalimplify.invoice.repository.InvoiceRepository;
import com.fiscalimplify.fiscalimplify.sefaz.service.SefazGateway;
import com.fiscalimplify.fiscalimplify.sefaz.vo.SefazReply;
import com.fiscalimplify.fiscalimplify.sefaz.vo.SefazTarget;
import com.fiscalimplify.fiscalimplify.sefaz.xml.XmlSupport;
import com.fiscalimplify.fiscalimplify.storage.service.DocumentStorage;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Envia a nota à SEFAZ e aplica a resposta. Nunca reenvia sem consultar a chave antes, e nunca chama a rede dentro
 * de transação.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InvoiceTransmitter {

	private static final String NUMBER_TAKEN = "539";

	private static final Set<String> SERVICE_FAILURES = Set.of("", "108", "109", "656", "999");

	private final InvoiceRepository invoiceRepository;

	private final SefazGateway gateway;

	private final DocumentStorage storage;

	private final TransactionTemplate transactionTemplate;

	public void transmit(UUID companyId, UUID invoiceId, SefazTarget target) {
		Invoice invoice = change(companyId, invoiceId, Invoice::startTransmission);
		SefazReply reply = authorize(target, invoice);
		if (reply == null) {
			return;
		}
		if (reply.isDuplicate()) {
			applyQuery(invoice, gateway.query(target, invoice.getAccessKey()));
			return;
		}
		applyAuthorization(invoice, reply);
	}

	public void synchronize(UUID companyId, UUID invoiceId, SefazTarget target) {
		Invoice invoice = invoiceRepository.getRequired(companyId, invoiceId);
		if (invoice.getStatus() == InvoiceStatus.SIGNED) {
			transmit(companyId, invoiceId, target);
			return;
		}
		if (invoice.getStatus() == InvoiceStatus.PROCESSING) {
			resolveProcessing(invoice, target);
			return;
		}
		if (invoice.isStoragePending()) {
			store(invoice);
		}
	}

	private void resolveProcessing(Invoice invoice, SefazTarget target) {
		SefazReply reply = gateway.query(target, invoice.getAccessKey());
		if (reply.isUnknownKey()) {
			transmit(invoice.getCompanyId(), invoice.getId(), target);
			return;
		}
		applyQuery(invoice, reply);
	}

	private SefazReply authorize(SefazTarget target, Invoice invoice) {
		try {
			return gateway.authorize(target, invoice.getAccessKey(), invoice.getPendingXml());
		}
		catch (ExternalServiceException exception) {
			log.warn("Nota {} sem resposta da SEFAZ; ficará em processamento até a consulta.", invoice.getId());
			return null;
		}
	}

	private void applyAuthorization(Invoice invoice, SefazReply reply) {
		if (reply.isAuthorized()) {
			conclude(invoice, reply);
			return;
		}
		if (reply.isInProgress() || SERVICE_FAILURES.contains(reply.statusCode())) {
			change(invoice, current -> current.note(reply));
			return;
		}
		change(invoice, current -> current.reject(reply, reply.isDenied() || NUMBER_TAKEN.equals(reply.statusCode())));
	}

	private void applyQuery(Invoice invoice, SefazReply reply) {
		if (reply.isAuthorized()) {
			conclude(invoice, reply);
			return;
		}
		if (reply.isCancelled()) {
			change(invoice, current -> current.registerCancellation(reply));
			return;
		}
		if (reply.isDenied()) {
			change(invoice, current -> current.reject(reply, true));
			return;
		}
		change(invoice, current -> current.note(reply));
	}

	private void conclude(Invoice invoice, SefazReply reply) {
		store(change(invoice, current -> current.authorize(reply, processed(current.getPendingXml(), reply.protocolXml()))));
	}

	private void store(Invoice invoice) {
		byte[] content = invoice.getPendingXml().getBytes(StandardCharsets.UTF_8);
		String key = invoice.storageKey();
		try {
			storage.put(key, content, "application/xml");
		}
		catch (ExternalServiceException exception) {
			log.warn("XML da nota {} ainda não foi para o armazenamento; continua guardado no banco.", invoice.getId());
			return;
		}
		change(invoice, current -> current.markStored(key, content));
	}

	private String processed(String signedXml, String protocolXml) {
		return XmlSupport.DECLARATION + "<nfeProc xmlns=\"" + XmlSupport.NFE_NAMESPACE + "\" versao=\"4.00\">" + signedXml + protocolXml + "</nfeProc>";
	}

	private Invoice change(Invoice invoice, Consumer<Invoice> operation) {
		return change(invoice.getCompanyId(), invoice.getId(), operation);
	}

	private Invoice change(UUID companyId, UUID invoiceId, Consumer<Invoice> operation) {
		return transactionTemplate.execute(status -> {
			Invoice current = invoiceRepository.getRequired(companyId, invoiceId);
			operation.accept(current);
			return invoiceRepository.saveAndFlush(current);
		});
	}

}
