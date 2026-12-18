package com.tdb.vazhipadu.offering;

import com.tdb.vazhipadu.temple.Temple;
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
import java.time.Instant;

@Entity
@Table(name = "offering")
public class Offering {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "temple_id", nullable = false)
    private Temple temple;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** Maximum quantity that can be booked per vazhipadu date; null means unlimited. */
    @Column(name = "daily_limit")
    private Integer dailyLimit;

    protected Offering() {
    }

    public Offering(Temple temple, String name, BigDecimal price, boolean active, Integer dailyLimit,
                    Instant createdAt) {
        this.temple = temple;
        this.name = name;
        this.price = price;
        this.active = active;
        this.dailyLimit = dailyLimit;
        this.createdAt = createdAt;
    }

    public void update(String name, BigDecimal price, boolean active, Integer dailyLimit) {
        this.name = name;
        this.price = price;
        this.active = active;
        this.dailyLimit = dailyLimit;
    }

    public boolean belongsTo(Long templeId) {
        return temple.getId().equals(templeId);
    }

    public Long getId() {
        return id;
    }

    public Temple getTemple() {
        return temple;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isActive() {
        return active;
    }

    public Integer getDailyLimit() {
        return dailyLimit;
    }
}
