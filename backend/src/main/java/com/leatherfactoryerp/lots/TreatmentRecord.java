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
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Fiche de production d'une étape. Elle se remplit en deux temps :
 * les paramètres d'entrée à l'ouverture ({@link TreatmentStatus#EN_COURS}), les résultats
 * une fois le foulon terminé ({@link TreatmentStatus#TERMINE}), éventuellement bien plus tard.
 */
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

    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false, length = 20)
    private TreatmentStatus status;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    /** Fin prévue, calculée à l'ouverture. Sert au déclenchement des notifications. */
    @Column(name = "expected_end_at", nullable = false)
    private LocalDateTime expectedEndAt;

    /** Fin réelle, renseignée à la saisie des résultats. */
    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "results_recorded_at")
    private Instant resultsRecordedAt;

    @Column(name = "operator_name", nullable = false)
    private String operatorName;

    /** Foulon employé ; nul en Finition, qui travaille à l'outil. */
    @Column(name = "drum_number")
    private String drumNumber;

    /** Outil de finition ; nul pour la Rivière et le Routanage. */
    @Column(name = "tool_name", length = 120)
    private String toolName;

    @Column(name = "input_pieces", nullable = false)
    private int inputPieces;

    @Column(name = "output_pieces")
    private Integer outputPieces;

    @Column(name = "waste_pieces")
    private Integer wastePieces;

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

    /** Ouvre la fiche avec les seuls paramètres connus au lancement du traitement. */
    public TreatmentRecord(
            Lot lot,
            TreatmentStage stage,
            LocalDateTime startedAt,
            int treatmentMinutes,
            String operatorName,
            String drumNumber,
            String toolName,
            int inputPieces,
            BigDecimal waterVolumeLitres,
            BigDecimal temperatureStartC,
            BigDecimal phStart,
            BigDecimal inputKilograms,
            String notes
    ) {
        this.lot = lot;
        this.stage = stage;
        this.status = TreatmentStatus.EN_COURS;
        this.startedAt = startedAt;
        this.treatmentMinutes = treatmentMinutes;
        this.expectedEndAt = startedAt.plusMinutes(treatmentMinutes);
        this.operatorName = operatorName;
        this.drumNumber = drumNumber;
        this.toolName = toolName;
        this.inputPieces = inputPieces;
        this.waterVolumeLitres = waterVolumeLitres;
        this.temperatureStartC = temperatureStartC;
        this.phStart = phStart;
        this.inputKilograms = inputKilograms;
        this.notes = notes;
    }

    /** Referme la fiche avec les résultats du foulon. */
    public void recordResults(
            int outputPieces,
            int wastePieces,
            BigDecimal temperatureEndC,
            BigDecimal phEnd,
            LocalDateTime completedAt,
            String notes
    ) {
        if (status == TreatmentStatus.TERMINE) {
            throw new IllegalArgumentException("Les résultats de cette fiche ont déjà été enregistrés.");
        }
        if (outputPieces + wastePieces != inputPieces) {
            throw new IllegalArgumentException("Sortie et pertes doivent correspondre exactement à la quantité entrante.");
        }
        this.outputPieces = outputPieces;
        this.wastePieces = wastePieces;
        this.temperatureEndC = temperatureEndC;
        this.phEnd = phEnd;
        this.completedAt = completedAt == null ? expectedEndAt : completedAt;
        this.resultsRecordedAt = Instant.now();
        this.status = TreatmentStatus.TERMINE;
        if (notes != null && !notes.isBlank()) {
            this.notes = notes;
        }
    }

    public boolean isPending() { return status == TreatmentStatus.EN_COURS; }

    public UUID getId() { return id; }
    public Lot getLot() { return lot; }
    public TreatmentStage getStage() { return stage; }
    public TreatmentStatus getStatus() { return status; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getExpectedEndAt() { return expectedEndAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public Instant getResultsRecordedAt() { return resultsRecordedAt; }
    public String getOperatorName() { return operatorName; }
    public String getDrumNumber() { return drumNumber; }
    public String getToolName() { return toolName; }
    public int getInputPieces() { return inputPieces; }
    public Integer getOutputPieces() { return outputPieces; }
    public Integer getWastePieces() { return wastePieces; }
    public BigDecimal getWaterVolumeLitres() { return waterVolumeLitres; }
    public BigDecimal getTemperatureStartC() { return temperatureStartC; }
    public BigDecimal getTemperatureEndC() { return temperatureEndC; }
    public BigDecimal getPhStart() { return phStart; }
    public BigDecimal getPhEnd() { return phEnd; }
    public int getTreatmentMinutes() { return treatmentMinutes; }
    public BigDecimal getInputKilograms() { return inputKilograms; }
    public String getChemicalFormula() { return chemicalFormula; }
    public void setChemicalFormula(String chemicalFormula) { this.chemicalFormula = chemicalFormula; }
    public String getNotes() { return notes; }
    public List<ChemicalUsage> getChemicalUsages() { return List.copyOf(chemicalUsages); }
    public void addChemicalUsage(ChemicalUsage chemicalUsage) { chemicalUsages.add(chemicalUsage); }
}
