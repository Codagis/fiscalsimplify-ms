package com.fiscalimplify.fiscalimplify.invoice.entity;

import com.fiscalimplify.fiscalimplify.commons.entity.BaseEntity;
import com.fiscalimplify.fiscalimplify.invoice.vo.InvoiceLine;
import com.fiscalimplify.fiscalimplify.taxrule.vo.ItemTaxation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Item da nota com a tributação calculada, para explicar depois de onde veio cada valor.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Entity
@Table(name = "invoice_item", uniqueConstraints = @UniqueConstraint(name = "uq_invoice_item_number", columnNames = {"invoice_id", "item_number"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InvoiceItem extends BaseEntity {

	@Column(name = "invoice_id", nullable = false, updatable = false)
	private UUID invoiceId;

	@Column(name = "item_number", nullable = false)
	private int itemNumber;

	@Column(name = "product_code", nullable = false, length = 60)
	private String productCode;

	@Column(name = "description", nullable = false, length = 120)
	private String description;

	@Column(name = "ncm", nullable = false, length = 8)
	private String ncm;

	@Column(name = "cfop", nullable = false, length = 4)
	private String cfop;

	@Column(name = "quantity", nullable = false, precision = 15, scale = 4)
	private BigDecimal quantity;

	@Column(name = "unit_price", nullable = false, precision = 21, scale = 10)
	private BigDecimal unitPrice;

	@Column(name = "total_amount", nullable = false, precision = 15, scale = 2)
	private BigDecimal totalAmount;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "taxation", nullable = false)
	private ItemTaxation taxation;

	public InvoiceItem(UUID invoiceId, InvoiceLine line) {
		this.invoiceId = invoiceId;
		this.itemNumber = line.number();
		this.productCode = line.request().productCode();
		this.description = line.request().description();
		this.ncm = line.request().ncm();
		this.cfop = line.taxation().definition().cfop();
		this.quantity = line.request().quantity();
		this.unitPrice = line.request().unitPrice();
		this.totalAmount = line.taxation().total();
		this.taxation = line.taxation();
	}

}
