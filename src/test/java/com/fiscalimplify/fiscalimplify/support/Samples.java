package com.fiscalimplify.fiscalimplify.support;

import com.fiscalimplify.fiscalimplify.company.dto.AddressRequest;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.FreightRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.InvoiceRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.ItemRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.PaymentRequest;
import com.fiscalimplify.fiscalimplify.invoice.dto.RecipientRequest;
import com.fiscalimplify.fiscalimplify.invoice.enums.BuyerPresence;
import com.fiscalimplify.fiscalimplify.invoice.enums.FreightMode;
import com.fiscalimplify.fiscalimplify.invoice.enums.InvoicePurpose;
import com.fiscalimplify.fiscalimplify.invoice.enums.PaymentMethod;
import com.fiscalimplify.fiscalimplify.taxrule.enums.RecipientType;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ContributionDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IbsCbsDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.IcmsDefinition;
import com.fiscalimplify.fiscalimplify.taxrule.vo.TaxDefinition;
import java.math.BigDecimal;
import java.util.List;

/**
 * Dados de exemplo dos testes. As alíquotas servem para conferir contas, não são orientação fiscal.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public final class Samples {

	private Samples() {
	}

	public static BigDecimal number(String value) {
		return new BigDecimal(value);
	}

	public static IssuerRequest company(String cnpj, int regime) {
		return new IssuerRequest(cnpj, "Empresa de Teste Ltda", "Teste", "060000015", regime, null, null,
				new AddressRequest("Avenida Beira Mar", "100", null, "Meireles", "2304400", "Fortaleza", "CE", "60165-121", "8533334444"));
	}

	public static RecipientRequest taxpayer() {
		return new RecipientRequest("11.444.777/0001-61", "Cliente Ltda", RecipientType.TAXPAYER, "060000015", "fiscal@cliente.com.br",
				new AddressRequest("Rua A", "10", "Sala 1", "Centro", "2304400", "Fortaleza", "CE", "60000000", null));
	}

	public static RecipientRequest consumerFrom(String state, String cityCode, String city) {
		return new RecipientRequest("529.982.247-25", "Consumidor", RecipientType.NON_TAXPAYER, null, null,
				new AddressRequest("Rua B", "20", null, "Centro", cityCode, city, state, "01001000", null));
	}

	public static ContributionDefinition contribution(String rate) {
		return new ContributionDefinition("01", number(rate), true);
	}

	public static IbsCbsDefinition ibsCbs() {
		return new IbsCbsDefinition("000", "000001", number("0.1"), number("0"), number("0.9"), null, null, null, null);
	}

	public static TaxDefinition normal(String cfop, IcmsDefinition icms) {
		return new TaxDefinition(cfop, "0", null, null, null, icms, null, null, null, contribution("1.65"), contribution("7.6"), ibsCbs(), null);
	}

	public static TaxDefinition internal() {
		return normal("5102", new IcmsDefinition("00", "3", number("20"), null, null, null, null));
	}

	public static ItemRequest item(TaxDefinition definition) {
		return new ItemRequest("SKU-1", "Camiseta algodão – azul", "61091000", null, "UN", number("2"), number("50.00"), null, null, null, definition);
	}

	public static InvoiceRequest invoice(RecipientRequest recipient, boolean finalConsumer, String total, ItemRequest... items) {
		return new InvoiceRequest(null, "Venda de mercadoria", InvoicePurpose.NORMAL, BuyerPresence.IN_PERSON, finalConsumer, recipient,
				List.of(items), new FreightRequest(FreightMode.NO_FREIGHT, null, null, null, null, null),
				List.of(new PaymentRequest(PaymentMethod.PIX, number(total), false, null, null)), null, null, null, "Pedido 1", "pedido-1");
	}

	public static InvoiceRequest sale() {
		return invoice(taxpayer(), false, "100.00", item(internal()));
	}

}
