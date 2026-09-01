package com.leatherfactoryerp.lots;

import com.leatherfactoryerp.chemicals.ChemicalUsage;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "treatment_records")
public class TreatmentRecord {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Lot lot;

    @Enumerated(EnumType.STRING) @Column(name = "stage", nullable = false)
    private TreatmentStage stage;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "completed_at", nullable = false)
    private LocalDateTime completedAt;

    @Column(name = "operator_name", nullable = false)
    private String operatorName;

    @Column(name = "drum_number", nullable = false)
    private String drumNumber;

    @Column(name = "input_pieces", nullable = false)
    private int inputPieces;

    @Column(name = "output_pieces", nullable = false)
    private int outputPieces;

    @Column(name = "waste_pieces", nullable = false)
    private int wastePieces;

    @Column(name = "water_volume_litres", nullable = false, precision = 14, scale = 3)
    private BigDecimal waterVolumeLitres;

    @Column(name = "temperature_start_c", precision = 6, scale = 2)
    private BigDecimal temperatureStartC;

    @Column(name = "temperature_end_c", precision = 6, scale = 2)
    private BigDecimal temperatureEndC;

    @Column(name = "ph_start", precision = 5, scale = 2)
    private BigDecimal phStart;

    @Column(name = "ph_end", precision = 5, scale = 2)
    private BigDecimal phEnd;

    @Column(name = "treatment_minutes", nullable = false)
    private int treatmentMinutes;

    @Column(name = "input_kilograms", precision = 14, scale = 3)
    private BigDecimal inputKilograms;

    @Column(name = "chemical_formula", length = 4000)
    private String chemicalFormula;

    @Column(name = "notes", length = 2000)
    private String notes;

    @OneToMany(mappedBy = "treatment", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<ChemicalUsage> chemicalUsages = new ArrayList<>();

    protected TreatmentRecord() {
    }

    public TreatmentRecord(
            Lot lot,
            TreatmentStage stage,
            LocalDateTime startedAt,
            LocalDateTime completedAt,
            String operatorName,
            String drumNumber,
            int inputPieces,
            int outputPieces,
            int wastePieces,
            BigDecimal waterVolumeLitres,
            BigDecimal temperatureStartC,
            BigDecimal temperatureEndC,
            BigDecimal phStart,
            BigDecimal phEnd,
            BigDecimal inputKilograms,
            String notes
    ) {
        this.lot = lot;
        this.stage = stage;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.operatorName = operatorName;
        this.drumNumber = drumNumber;
        this.inputPieces = inputPieces;
        this.outputPieces = outputPieces;
        this.wastePieces = wastePieces;
        this.waterVolumeLitres = waterVolumeLitres;
        this.temperatureStartC = temperatureStartC;
        this.temperatureEndC = temperatureEndC;
        this.phStart = phStart;
        this.phEnd = phEnd;
        this.treatmentMinutes = Math.toIntExact(java.time.Duration.between(startedAt, completedAt).toMinutes());
        this.inputKilograms = inputKilograms;
        this.notes = notes;
    }

    public UUID getId() {
        return id;
    }

    public TreatmentStage getStage() {
        return stage;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public String getDrumNumber() {
        return drumNumber;
    }

    public int getInputPieces() {
        return inputPieces;
    }

    public int getOutputPieces() {
        return outputPieces;
    }

    public int getWastePieces() {
        return wastePieces;
    }

    public BigDecimal getWaterVolumeLitres() {
        return waterVolumeLitres;
    }

    public BigDecimal getTemperatureStartC() {
        return temperatureStartC;
    }

    public BigDecimal getTemperatureEndC() {
        return temperatureEndC;
    }

    public BigDecimal getPhStart() {
        return phStart;
    }

    public BigDecimal getPhEnd() {
        return phEnd;
    }

    public int getTreatmentMinutes() {
        return treatmentMinutes;
    }

    public BigDecimal getInputKilograms() {
        return inputKilograms;
    }

    public String getChemicalFormula() {
        return chemicalFormula;
    }

    public void setChemicalFormula(String chemicalFormula) {
        this.chemicalFormula = chemicalFormula;
    }

    public String getNotes() {
        return notes;
    }

    public List<ChemicalUsage> getChemicalUsages() {
        return List.copyOf(chemicalUsages);
    }

    public void addChemicalUsage(ChemicalUsage chemicalUsage) {
        chemicalUsages.add(chemicalUsage);
    }
}
