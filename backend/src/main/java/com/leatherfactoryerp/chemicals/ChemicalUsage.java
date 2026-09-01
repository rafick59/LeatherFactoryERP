package com.leatherfactoryerp.chemicals;

import com.leatherfactoryerp.lots.TreatmentRecord;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "treatment_chemical_usages")
public class ChemicalUsage {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "treatment_id", nullable = false)
    private TreatmentRecord treatment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chemical_id", nullable = false)
    private ChemicalProduct chemical;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal quantity;

    protected ChemicalUsage() {
    }

    public ChemicalUsage(TreatmentRecord treatment, ChemicalProduct chemical, BigDecimal quantity) {
        this.treatment = treatment;
        this.chemical = chemical;
        this.quantity = quantity;
    }

    public ChemicalProduct getChemical() {
        return chemical;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }
}
