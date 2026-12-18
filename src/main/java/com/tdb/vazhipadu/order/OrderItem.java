package com.tdb.vazhipadu.order;

import com.tdb.vazhipadu.offering.Offering;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * One offering on an order. Name and unit price are copied from the offering at booking time, so a
 * later price change never alters what the devotee was charged.
 */
@Entity
@Table(name = "order_item")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private VazhipaduOrder order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offering_id", nullable = false)
    private Offering offering;

    @Column(name = "offering_name", nullable = false, length = 100)
    private String offeringName;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;

    protected OrderItem() {
    }

    OrderItem(VazhipaduOrder order, Offering offering, int quantity) {
        this.order = order;
        this.offering = offering;
        this.offeringName = offering.getName();
        this.unitPrice = offering.getPrice();
        this.quantity = quantity;
        this.lineTotal = Money.of(unitPrice.multiply(BigDecimal.valueOf(quantity)));
    }

    public Long getOfferingId() {
        return offering.getId();
    }

    public String getOfferingName() {
        return offeringName;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}
