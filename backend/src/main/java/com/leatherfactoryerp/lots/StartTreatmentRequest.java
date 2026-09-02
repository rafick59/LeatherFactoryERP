package com.leatherfactoryerp.lots;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Paramètres connus au lancement du traitement. Les résultats arrivent plus tard. */
public record StartTreatmentRequest(
        @NotNull TreatmentStage stage,
        @NotNull LocalDateTime startedAt,
        @Positive(message = "La durée doit être supérieure à zéro.") int durationMinutes,
        @NotBlank String operatorName,
        /** Foulon pour la Rivière et le Routanage ; outil pour la Finition. */
        String drumNumber,
        String toolName,
        @Positive BigDecimal inputKilograms,
        @Positive int inputPieces,
        @NotNull @PositiveOrZero BigDecimal waterVolumeLitres,
        @PositiveOrZero BigDecimal temperatureStartC,
        @PositiveOrZero BigDecimal phStart,
        String notes,
        List<@Valid ChemicalUsageRequest> chemicalUsages
) {}
