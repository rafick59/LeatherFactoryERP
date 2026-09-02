package com.leatherfactoryerp.lots;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public record LotHistoryResponse(
        List<TreatmentHistory> treatments,
        List<EventHistory> events
) {
    public record TreatmentHistory(
            String stage,
            String status,
            LocalDateTime startedAt,
            LocalDateTime expectedEndAt,
            LocalDateTime completedAt,
            String operatorName,
            String drumNumber,
            String toolName,
            int inputPieces,
            Integer outputPieces,
            Integer wastePieces,
            BigDecimal waterVolumeLitres,
            BigDecimal temperatureStartC,
            BigDecimal temperatureEndC,
            BigDecimal phStart,
            BigDecimal phEnd,
            int treatmentMinutes,
            BigDecimal inputKilograms,
            String notes,
            List<ChemicalUsageHistory> chemicalUsages
    ) {}


    public record ChemicalUsageHistory(String chemicalId, String chemicalName, String unit, BigDecimal quantity) {}

    public record EventHistory(
            String eventType,
            String title,
            String description,
            Instant occurredAt
    ) {}
}
