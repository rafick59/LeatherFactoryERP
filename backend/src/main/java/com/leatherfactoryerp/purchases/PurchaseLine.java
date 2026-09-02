package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.PurchaseQuality;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * Ligne d'achat : une qualité, sa quantité et son prix propre.
 * Un achat de 50 peaux bovines peut ainsi se répartir en 40 premières, 5 deuxièmes et 5 écarts,
 * chacune négociée à son prix.
 */
@Entity
@Table(name = "purchase_lines")
public class PurchaseLine {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_id", nullable = false)
    private Purchase purchase;

    @Enumerated(EnumType.STRING)
    @Column(name = "purchase_quality", nullable = false, length = 20)
    private PurchaseQuality quality;

    @Column(nullable = false)
    private int pieces;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal kilograms;

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 3)
    private BigDecimal unitPrice;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    protected PurchaseLine() {
    }

    public PurchaseLine(Purchase purchase, PurchaseQuality quality, int pieces, BigDecimal kilograms, BigDecimal unitPrice) {
        this.id = UUID.randomUUID();
        this.purchase = purchase;
        this.quality = quality;
        this.pieces = pieces;
        this.kilograms = kilograms;
        this.unitPrice = unitPrice;
        this.totalAmount = billedQuantity().multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
    }

    /** Le bovin est facturé au kilogramme, l'ovin et le caprin à la pièce. */
    public BigDecimal billedQuantity() {
        return purchase.getHideKind().isBovin() ? kilograms : BigDecimal.valueOf(pieces);
    }

    /** Prix moyen d'une peau, utilisé pour valoriser une répartition partielle vers un lot. */
    public BigDecimal amountForPieces(int allocatedPieces) {
        if (pieces == 0) return BigDecimal.ZERO;
        return totalAmount
                .multiply(BigDecimal.valueOf(allocatedPieces))
                .divide(BigDecimal.valueOf(pieces), 2, RoundingMode.HALF_UP);
    }

    public UUID getId() { return id; }
    public Purchase getPurchase() { return purchase; }
    public PurchaseQuality getQuality() { return quality; }
    public int getPieces() { return pieces; }
    public BigDecimal getKilograms() { return kilograms; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getTotalAmount() { return totalAmount; }
}
