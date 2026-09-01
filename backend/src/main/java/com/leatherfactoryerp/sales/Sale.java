package com.leatherfactoryerp.sales;

import com.leatherfactoryerp.lots.Lot;
import com.leatherfactoryerp.lots.ProductStage;
import com.leatherfactoryerp.lots.QualityGrade;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "sales")
public class Sale {
    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lot_id", nullable = false)
    private Lot lot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id")
    private Client client;

    @Column(name = "sale_date", nullable = false)
    private Instant saleDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage", nullable = false)
    private ProductStage stage;

    @Enumerated(EnumType.STRING)
    @Column(name = "quality", nullable = false, length = 10)
    private QualityGrade quality;

    @Enumerated(EnumType.STRING)
    @Column(name = "unit", nullable = false)
    private SaleUnit unit;

    @Column(name = "quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    protected Sale() {
    }

    public Sale(String id, Lot lot, Client client, ProductStage stage, QualityGrade quality, SaleUnit unit, BigDecimal quantity, BigDecimal unitPrice) {
        this.id = id;
        this.lot = lot;
        this.client = client;
        this.saleDate = Instant.now();
        this.stage = stage;
        this.quality = quality;
        this.unit = unit;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.totalAmount = quantity.multiply(unitPrice);
    }

    public String getId() {
        return id;
    }

    public Lot getLot() {
        return lot;
    }

    public Client getClient() {
        return client;
    }

    public Instant getSaleDate() {
        return saleDate;
    }

    public ProductStage getStage() { return stage; }

    public QualityGrade getQuality() {
        return quality;
    }

    public SaleUnit getUnit() {
        return unit;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }
}