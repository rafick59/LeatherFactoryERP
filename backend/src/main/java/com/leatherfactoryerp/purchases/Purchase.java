package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.HideKind;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Réception fournisseur. L'en-tête porte le fournisseur, l'espèce et la date ;
 * les quantités et les prix vivent dans les lignes, une par qualité.
 * Un achat n'appartient pas à un lot : ses lignes sont réparties vers un ou plusieurs lots.
 */
@Entity
@Table(name = "purchases")
public class Purchase {
    @Id
    private String id;

    @Column(name = "supplier_name", nullable = false)
    private String supplierName;

    @Enumerated(EnumType.STRING)
    @Column(name = "hide_kind", nullable = false)
    private HideKind hideKind;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "purchase_date", nullable = false)
    private LocalDate purchaseDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "purchase", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<PurchaseLine> lines = new ArrayList<>();

    protected Purchase() {
    }

    public Purchase(String id, String supplierName, HideKind hideKind, LocalDate purchaseDate) {
        this.id = id;
        this.supplierName = supplierName;
        this.hideKind = hideKind;
        this.purchaseDate = purchaseDate;
        this.totalAmount = BigDecimal.ZERO;
        this.createdAt = Instant.now();
    }

    public void addLine(PurchaseLine line) {
        lines.add(line);
        totalAmount = totalAmount.add(line.getTotalAmount());
    }

    public int totalPieces() {
        return lines.stream().mapToInt(PurchaseLine::getPieces).sum();
    }

    public BigDecimal totalKilograms() {
        return lines.stream().map(PurchaseLine::getKilograms).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String getId() { return id; }
    public String getSupplierName() { return supplierName; }
    public HideKind getHideKind() { return hideKind; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public Instant getCreatedAt() { return createdAt; }
    public List<PurchaseLine> getLines() { return lines; }
}
