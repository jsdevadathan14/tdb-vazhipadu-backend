package com.tdb.vazhipadu.order;

import com.tdb.vazhipadu.offering.Offering;
import com.tdb.vazhipadu.temple.Temple;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A devotee's booking of one or more offerings for a vazhipadu date. Named to avoid the SQL/JPQL keyword ORDER. */
@Entity
@Table(name = "orders")
public class VazhipaduOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "temple_id", nullable = false)
    private Temple temple;

    @Column(name = "devotee_name", nullable = false, length = 100)
    private String devoteeName;

    @Column(nullable = false, length = 10)
    private String phone;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Nakshatra nakshatra;

    @Column(name = "vazhipadu_date", nullable = false)
    private LocalDate vazhipaduDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderItem> items = new ArrayList<>();

    protected VazhipaduOrder() {
    }

    public VazhipaduOrder(Temple temple, String devoteeName, String phone, Nakshatra nakshatra,
                          LocalDate vazhipaduDate, Instant createdAt) {
        this.temple = temple;
        this.devoteeName = devoteeName;
        this.phone = phone;
        this.nakshatra = nakshatra;
        this.vazhipaduDate = vazhipaduDate;
        this.status = OrderStatus.BOOKED;
        this.createdAt = createdAt;
        this.totalAmount = Money.ZERO;
    }

    /** Adds a line and keeps the order total equal to the sum of its line totals. */
    public void addItem(Offering offering, int quantity) {
        OrderItem item = new OrderItem(this, offering, quantity);
        items.add(item);
        totalAmount = Money.of(totalAmount.add(item.getLineTotal()));
    }

    /** Callers check the business rules first; this only records the transition. */
    public void cancel(Instant at) {
        this.status = OrderStatus.CANCELLED;
        this.cancelledAt = at;
    }

    public boolean isCancelled() {
        return status == OrderStatus.CANCELLED;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public Long getId() {
        return id;
    }

    public Temple getTemple() {
        return temple;
    }

    public String getDevoteeName() {
        return devoteeName;
    }

    public String getPhone() {
        return phone;
    }

    public Nakshatra getNakshatra() {
        return nakshatra;
    }

    public LocalDate getVazhipaduDate() {
        return vazhipaduDate;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }
}
