package com.fiscalimplify.fiscalimplify.invoice.service;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.commons.vo.AccessKey;
import com.fiscalimplify.fiscalimplify.commons.vo.Cnpj;
import com.fiscalimplify.fiscalimplify.commons.vo.Cpf;
import com.fiscalimplify.fiscalimplify.commons.vo.StateRegistration;
import com.fiscalimplify.fiscalimplify.invoice.dto.ElectronicPaymentRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.ItemReferenceRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.ItemRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.PaymentRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.RecipientRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.TaxableUnitRequest;
import com.fiscalimplify.fiscalimplify.invoice.enums.BuyerPresence;
import com.fiscalimplify.fiscalimplify.invoice.enums.InvoicePurpose;
import com.fiscalimplify.fiscalimplify.invoice.enums.PaymentMethod;
import com.fiscalimplify.fiscalimplify.taxrule.enums.RecipientType;
import com.fiscalimplify.fiscalimplify.taxrule.vo.Percentages;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Regras do pedido que não dependem de tributação: destinatário, referências, pagamento, códigos de produto e
 * intermediador.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
public class InvoiceRequestValidator {

	private static final Set<Integer> GTIN_LENGTHS = Set.of(8, 12, 13, 14);

	public static final String WITHOUT_GTIN = "SEM GTIN";

	public void requireValid(InvoiceRequest request) {
		requireRecipient(request);
		requireReferences(request);
		request.items().forEach(this::requireItem);
		DomainGuard.require(request.presence() != BuyerPresence.NOT_APPLICABLE || request.purpose() != InvoicePurpose.NORMAL,
				"invalid_presence", "Informe a presença do comprador em notas normais.");
		DomainGuard.require(request.intermediary() == null || request.presence().isIntermediaryRequired(), "invalid_intermediary",
				"Intermediador só pode ser informado em venda não presencial.");
		Optional.ofNullable(request.intermediary()).ifPresent(intermediary -> Cnpj.of(intermediary.cnpj()));
	}

	public void requirePaid(InvoiceRequest request, BigDecimal total) {
		List<PaymentRequest> payments = request.payments();
		if (!request.purpose().hasPayment()) {
			DomainGuard.require(payments.isEmpty(), "unexpected_payment", "Nota de ajuste ou devolução não leva pagamento.");
			return;
		}
		DomainGuard.require(!payments.isEmpty(), "payment_required", "Informe a forma de pagamento, ou NONE quando não houver.");
		payments.forEach(this::requirePayment);
		boolean unpaid = payments.stream().anyMatch(payment -> payment.method() == PaymentMethod.NONE);
		if (unpaid) {
			DomainGuard.require(payments.size() == 1 && payments.getFirst().amount().signum() == 0, "invalid_payment",
					"Sem pagamento exige um único pagamento com valor zero.");
			return;
		}
		BigDecimal paid = payments.stream().map(PaymentRequest::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
		DomainGuard.require(paid.subtract(Percentages.orZero(request.change())).compareTo(total) == 0, "payment_total_mismatch",
				"Pagamentos menos troco devem somar " + total.toPlainString() + ", o total da nota com impostos.");
	}

	private void requireRecipient(InvoiceRequest request) {
		RecipientRequest recipient = request.recipient();
		requireDocument(recipient.document());
		request.recipient().address().toAddress();
		boolean taxpayer = recipient.stateRegistrationIndicator() == RecipientType.TAXPAYER;
		DomainGuard.require(!taxpayer || StringUtils.hasText(recipient.stateRegistration()), "state_registration_required",
				"Destinatário contribuinte precisa da Inscrição Estadual.");
		DomainGuard.require(taxpayer || !StringUtils.hasText(recipient.stateRegistration()), "unexpected_state_registration",
				"Só o destinatário contribuinte informa Inscrição Estadual.");
		if (taxpayer) {
			StateRegistration.of(recipient.stateRegistration(), BrazilianState.of(recipient.address().state()));
		}
		DomainGuard.require(recipient.stateRegistrationIndicator() != RecipientType.NON_TAXPAYER || request.finalConsumer(),
				"final_consumer_required", "Venda a não contribuinte deve ser marcada como consumidor final.");
	}

	private void requireDocument(String document) {
		if (document.replaceAll("[.\\s-]", "").length() == 11) {
			Cpf.of(document);
			return;
		}
		Cnpj.of(document);
	}

	private void requireReferences(InvoiceRequest request) {
		request.referencedAccessKeys().forEach(AccessKey::of);
		List<ItemReferenceRequest> references = request.items().stream().map(ItemRequest::reference).filter(Objects::nonNull).toList();
		references.forEach(reference -> AccessKey.of(reference.accessKey()));
		DomainGuard.require(references.isEmpty() || request.purpose() == InvoicePurpose.RETURN, "unexpected_reference",
				"Referência por item só é aceita em devolução.");
		DomainGuard.require(references.isEmpty() || request.referencedAccessKeys().isEmpty(), "duplicated_reference",
				"Referencie a nota original no cabeçalho ou nos itens, nunca nos dois.");
		boolean referenced = !request.referencedAccessKeys().isEmpty() || references.size() == request.items().size();
		DomainGuard.require(!request.purpose().requiresReference() || referenced, "reference_required",
				"Nota complementar ou de devolução precisa referenciar a nota original.");
	}

	private void requireItem(ItemRequest item) {
		DomainGuard.require(item.ncm().matches("\\d{8}"), "invalid_ncm", "O NCM deve ter 8 dígitos: " + item.ncm() + ".");
		requireGtin(item.gtin());
		Optional.ofNullable(item.taxableUnit()).map(TaxableUnitRequest::gtin).ifPresent(this::requireGtin);
	}

	private void requireGtin(String gtin) {
		if (!StringUtils.hasText(gtin) || WITHOUT_GTIN.equals(gtin)) {
			return;
		}
		DomainGuard.require(gtin.matches("\\d+") && GTIN_LENGTHS.contains(gtin.length()) && gtinSum(gtin) % 10 == 0, "invalid_gtin",
				"Código de barras inválido: " + gtin + ". Use SEM GTIN quando não houver.");
	}

	private int gtinSum(String gtin) {
		return IntStream.range(0, gtin.length())
				.map(position -> (gtin.charAt(gtin.length() - 1 - position) - '0') * (1 + 2 * (position % 2)))
				.sum();
	}

	private void requirePayment(PaymentRequest payment) {
		DomainGuard.require(payment.method() != PaymentMethod.OTHER || StringUtils.hasText(payment.description()), "payment_description_required",
				"Descreva o meio de pagamento quando usar OTHER.");
		DomainGuard.require(payment.electronic() == null || payment.method().isElectronic(), "unexpected_electronic_payment",
				"Dados de transação só valem para cartão e Pix dinâmico.");
		Optional.ofNullable(payment.electronic()).map(ElectronicPaymentRequest::institutionCnpj).filter(StringUtils::hasText)
				.ifPresent(Cnpj::of);
	}

}
