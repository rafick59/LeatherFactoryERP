package com.leatherfactoryerp.lots;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "lots")
public class Lot {
    @Id
    private String id;

    @Column(name = "supplier_name", nullable = false)
    private String supplierName;

    @Enumerated(EnumType.STRING)
    @Column(name = "hide_kind", nullable = false)
    private HideKind hideKind;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private LotStatus status;

    @Column(name = "reception_date", nullable = false)
    private LocalDate receptionDate;

    @Column(name = "received_weight_kg", nullable = false, precision = 14, scale = 3)
    private BigDecimal receivedWeightKg;

    @Column(name = "received_pieces", nullable = false)
    private int receivedPieces;

    @Column(name = "purchase_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal purchaseAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "purchase_quality", length = 20)
    private PurchaseQuality purchaseQuality;

    @Column(name = "drum_number")
    private String drumNumber;
    @Column(name = "notes", length = 2000)
    private String notes;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "lot")
    private final List<TreatmentRecord> treatments = new ArrayList<>();

    @OneToMany(mappedBy = "lot", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<LotQualityBalance> balances = new ArrayList<>();

    protected Lot() {
    }

    public Lot(
            String id,
            String supplierName,
            HideKind hideKind,
            LocalDate receptionDate,
            BigDecimal receivedWeightKg,
            int receivedPieces,
            String notes
    ) {
        this.id = id;
        this.supplierName = supplierName;
        this.hideKind = hideKind;
        this.status = LotStatus.RECU;
        this.receptionDate = receptionDate;
        this.receivedWeightKg = receivedWeightKg;
        this.receivedPieces = receivedPieces;
        this.purchaseAmount = BigDecimal.ZERO;
        this.notes = notes;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public HideKind getHideKind() {
        return hideKind;
    }

    public LotStatus getStatus() {
        return status;
    }

    public LocalDate getReceptionDate() {
        return receptionDate;
    }

    public BigDecimal getReceivedWeightKg() {
        return receivedWeightKg;
    }

    public int getReceivedPieces() {
        return receivedPieces;
    }

    public BigDecimal getPurchaseAmount() {
        return purchaseAmount;
    }

    public PurchaseQuality getPurchaseQuality() {
        return purchaseQuality;
    }

    public void setPurchaseQuality(PurchaseQuality purchaseQuality) {
        this.purchaseQuality = purchaseQuality;
    }

    public String getDrumNumber() {
        return drumNumber;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<LotQualityBalance> getBalances() {
        return balances;
    }

    public void setPurchaseAmount(BigDecimal purchaseAmount) {
        this.purchaseAmount = purchaseAmount;
    }

    public void addBalance(LotQualityBalance balance) {
        balances.add(balance);
    }

    public void setDrumNumber(String drumNumber) {
        this.drumNumber = drumNumber;
    }

    public void advanceTo(LotStatus newStatus, String newDrumNumber) {
        this.status = newStatus;
        this.drumNumber = newDrumNumber;
    }
}