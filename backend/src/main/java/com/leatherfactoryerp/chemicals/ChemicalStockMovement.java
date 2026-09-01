package com.leatherfactoryerp.chemicals;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "chemical_stock_movements")
public class ChemicalStockMovement {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chemical_id", nullable = false)
    private ChemicalProduct chemical;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal quantity;

    @Column(nullable = false)
    private String reason;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected ChemicalStockMovement() {
    }

    public ChemicalStockMovement(ChemicalProduct chemical, BigDecimal quantity, String reason) {
        this.chemical = chemical;
        this.quantity = quantity;
        this.reason = reason;
        this.occurredAt = Instant.now();
    }
}
