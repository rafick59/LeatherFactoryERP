package com.leatherfactoryerp.lots;

import com.leatherfactoryerp.chemicals.ChemicalUsage;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Fiche de production, telle qu'affichée et imprimée. */
public record TreatmentSheetResponse(
        String id,
        String lotId,
        HideKind hideKind,
        TreatmentStage stage,
        String stageLabel,
        TreatmentStatus status,
        String statusLabel,
        LocalDateTime startedAt,
        LocalDateTime expectedEndAt,
        LocalDateTime completedAt,
        int treatmentMinutes,
        String operatorName,
        String drumNumber,
        String toolName,
        int inputPieces,
        BigDecimal inputKilograms,
        BigDecimal waterVolumeLitres,
        BigDecimal temperatureStartC,
        BigDecimal temperatureEndC,
        BigDecimal phStart,
        BigDecimal phEnd,
        Integer outputPieces,
        Integer wastePieces,
        String notes,
        String chemicalFormula,
        List<Usage> chemicalUsages
) {
    public record Usage(String chemicalId, String chemicalName, String unit, BigDecimal quantity) {}

    public static TreatmentSheetResponse from(TreatmentRecord treatment) {
        return new TreatmentSheetResponse(
                treatment.getId().toString(),
                treatment.getLot().getId(),
                treatment.getLot().getHideKind(),
                treatment.getStage(),
                treatment.getStage().label(),
                treatment.getStatus(),
                treatment.getStatus().getLabel(),
                treatment.getStartedAt(),
                treatment.getExpectedEndAt(),
                treatment.getCompletedAt(),
                treatment.getTreatmentMinutes(),
                treatment.getOperatorName(),
                treatment.getDrumNumber(),
                treatment.getToolName(),
                treatment.getInputPieces(),
                treatment.getInputKilograms(),
                treatment.getWaterVolumeLitres(),
                treatment.getTemperatureStartC(),
                treatment.getTemperatureEndC(),
                treatment.getPhStart(),
                treatment.getPhEnd(),
                treatment.getOutputPieces(),
                treatment.getWastePieces(),
                treatment.getNotes(),
                treatment.getChemicalFormula(),
                treatment.getChemicalUsages().stream().map(TreatmentSheetResponse::toUsage).toList()
        );
    }

    private static Usage toUsage(ChemicalUsage usage) {
        return new Usage(
                usage.getChemical().getId(),
                usage.getChemical().getName(),
                usage.getChemical().getUnit(),
                usage.getQuantity());
    }
}
