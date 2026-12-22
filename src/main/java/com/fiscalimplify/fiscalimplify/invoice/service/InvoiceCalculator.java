package com.fiscalimplify.fiscalimplify.invoice.service;

import com.fiscalimplify.fiscalimplify.commons.enums.BrazilianState;
import com.fiscalimplify.fiscalimplify.commons.enums.FiscalEnvironment;
import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import com.fiscalimplify.fiscalimplify.company.entity.Issuer;
import com.fiscalimplify.fiscalimplify.invoice.dto.FreightRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.ItemRequest;
import com.fiscalimplify.fiscalimplify.invoice.vo.CalculatedInvoice;
import com.fiscalimplify.fiscalimplify.invoice.vo.InvoiceLine;
import com.fiscalimplify.fiscalimplify.invoice.vo.InvoiceTotals;
import com.fiscalimplify.fiscalimplify.taxrule.service.CearaTaxPolicy;
import com.fiscalimplify.fiscalimplify.taxrule.service.TaxCalculator;
import com.fiscalimplify.fiscalimplify.taxrule.service.TaxDefinitionValidator;
import com.fiscalimplify.fiscalimplify.taxrule.service.TaxRuleService;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ItemAmounts;
import com.fiscalimplify.fiscalimplify.taxrule.vo.Percentages;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxContext;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxDefinition;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Confere o pedido, encontra a tributação de cada item e soma os totais. Não reserva número nem grava nada.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Component
@RequiredArgsConstructor
public class InvoiceCalculator {

	private static final LocalDate PAYMENT_LINK_START = LocalDate.of(2027, 2, 1);

	private final InvoiceRequestValidator requestValidator;

	private final TaxRuleService taxRuleService;

	private final TaxDefinitionValidator definitionValidator;

	private final TaxCalculator taxCalculator;

	private final CearaTaxPolicy cearaTaxPolicy;

	public CalculatedInvoice calculate(Issuer issuer, FiscalEnvironment environment, InvoiceRequest request) {
		requestValidator.requireValid(request);
		OffsetDateTime issuedAt = OffsetDateTime.now(issuer.getState().zone()).truncatedTo(ChronoUnit.SECONDS);
		TaxContext context = new TaxContext(issuer.getTaxRegime(), issuer.getIbsCbsRegimeCode(), issuer.getIcmsBaseIncludesIbsCbs(),
				issuer.getState(), BrazilianState.of(request.recipient().address().state()),
				request.recipient().stateRegistrationIndicator(), request.finalConsumer(), issuedAt.toLocalDate());
		List<ItemAmounts> amounts = amounts(request);
		List<InvoiceLine> lines = IntStream.range(0, request.items().size())
				.mapToObj(position -> line(issuer, context, position + 1, request.items().get(position), amounts.get(position)))
				.toList();
		DomainGuard.require(lines.stream().map(line -> isOutbound(line.taxation().definition().cfop())).distinct().count() == 1,
				"mixed_operations", "Uma nota não pode misturar CFOP de entrada e de saída.");
		InvoiceTotals totals = InvoiceTotals.of(lines);
		requestValidator.requirePaid(request, totals.total());
		return new CalculatedInvoice(issuer, environment, issuedAt, request, context, lines, totals, warnings(request, context, lines));
	}

	public static boolean isOutbound(String cfop) {
		return cfop.charAt(0) >= '5';
	}

	private InvoiceLine line(Issuer issuer, TaxContext context, int number, ItemRequest item, ItemAmounts amounts) {
		TaxDefinition definition = Optional.ofNullable(item.taxOverride())
				.orElseGet(() -> taxRuleService.resolve(issuer.getId(), item.productCode(), item.ncm(), context));
		definitionValidator.requireValid(definition, context);
		return new InvoiceLine(number, item, taxCalculator.calculate(definition, amounts, context));
	}

	private List<ItemAmounts> amounts(InvoiceRequest request) {
		List<BigDecimal> gross = request.items().stream()
				.map(item -> Percentages.money(item.quantity().multiply(item.unitPrice())))
				.toList();
		FreightRequest freight = request.freight();
		List<BigDecimal> freights = Apportionment.distribute(freight.amount(), gross);
		List<BigDecimal> insurances = Apportionment.distribute(freight.insurance(), gross);
		List<BigDecimal> others = Apportionment.distribute(freight.otherExpenses(), gross);
		return IntStream.range(0, gross.size())
				.mapToObj(position -> new ItemAmounts(gross.get(position), discount(request.items().get(position), gross.get(position)),
						freights.get(position), insurances.get(position), others.get(position)))
				.toList();
	}

	private BigDecimal discount(ItemRequest item, BigDecimal gross) {
		BigDecimal discount = Percentages.money(Percentages.orZero(item.discount()));
		DomainGuard.require(discount.compareTo(gross) <= 0, "invalid_discount",
				"O desconto do produto " + item.productCode() + " é maior que o valor dele.");
		return discount;
	}

	private List<String> warnings(InvoiceRequest request, TaxContext context, List<InvoiceLine> lines) {
		Stream<String> taxWarnings = lines.stream()
				.flatMap(line -> cearaTaxPolicy.review(line.taxation().definition(), context).stream()
						.map(warning -> "Item " + line.number() + ": " + warning));
		return Stream.concat(taxWarnings, paymentWarning(request, context).stream()).toList();
	}

	private Optional<String> paymentWarning(InvoiceRequest request, TaxContext context) {
		boolean unlinked = request.payments().stream()
				.filter(payment -> payment.method().isElectronic())
				.anyMatch(payment -> payment.electronic() == null || !payment.electronic().integrated());
		if (context.originState() != BrazilianState.CE || context.issueDate().isBefore(PAYMENT_LINK_START) || !unlinked) {
			return Optional.empty();
		}
		return Optional.of("O Ceará está exigindo por etapas a vinculação do pagamento eletrônico à nota (IN 87/2025 e IN 107/2026). Confirme com a contabilidade se a empresa já está obrigada.");
	}

}
