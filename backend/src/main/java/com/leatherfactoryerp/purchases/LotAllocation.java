package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.Lot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Quantité d'une ligne d'achat affectée à un lot. Une même ligne peut alimenter
 * plusieurs lots : c'est cette table qui porte la répartition.
 */
@Entity
@Table(name = "lot_allocations")
public class LotAllocation {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lot_id", nullable = false)
    private Lot lot;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_line_id", nullable = false)
    private PurchaseLine purchaseLine;

    @Column(nullable = false)
    private int pieces;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal kilograms;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected LotAllocation() {
    }

    public LotAllocation(Lot lot, PurchaseLine purchaseLine, int pieces, BigDecimal kilograms) {
        this.id = UUID.randomUUID();
        this.lot = lot;
        this.purchaseLine = purchaseLine;
        this.pieces = pieces;
        this.kilograms = kilograms;
        this.amount = purchaseLine.amountForPieces(pieces);
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Lot getLot() { return lot; }
    public PurchaseLine getPurchaseLine() { return purchaseLine; }
    public int getPieces() { return pieces; }
    public BigDecimal getKilograms() { return kilograms; }
    public BigDecimal getAmount() { return amount; }
    public Instant getCreatedAt() { return createdAt; }
}
