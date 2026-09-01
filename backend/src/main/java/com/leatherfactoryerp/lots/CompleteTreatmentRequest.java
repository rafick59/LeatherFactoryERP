package com.leatherfactoryerp.lots;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CompleteTreatmentRequest(
        @NotNull TreatmentStage stage,
        @NotNull LocalDateTime startedAt,
        @Positive int durationMinutes,
        @NotBlank String operatorName,
        @NotBlank String drumNumber,
        @Positive BigDecimal inputKilograms,
        @Positive int inputPieces,
        @PositiveOrZero int outputPieces,
        @PositiveOrZero int wastePieces,
        @NotNull @PositiveOrZero BigDecimal waterVolumeLitres,
        @PositiveOrZero BigDecimal temperatureStartC,
        @PositiveOrZero BigDecimal temperatureEndC,
        @PositiveOrZero BigDecimal phStart,
        @PositiveOrZero BigDecimal phEnd,
        String notes,
        List<@Valid ChemicalUsageRequest> chemicalUsages,
        List<@Valid QualityOutputRequest> qualityOutputs
) {
}

