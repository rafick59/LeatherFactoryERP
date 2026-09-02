package com.leatherfactoryerp.lots;

import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Résultats du foulon, saisis à la fin du traitement. */
public record RecordResultsRequest(
        @PositiveOrZero int outputPieces,
        @PositiveOrZero int wastePieces,
        @PositiveOrZero BigDecimal temperatureEndC,
        @PositiveOrZero BigDecimal phEnd,
        /** Fin réelle ; la fin prévue est retenue si elle n'est pas précisée. */
        LocalDateTime completedAt,
        String notes,
        List<@Valid QualityOutputRequest> qualityOutputs
) {}
