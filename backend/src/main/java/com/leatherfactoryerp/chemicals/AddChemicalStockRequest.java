package com.leatherfactoryerp.chemicals;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record AddChemicalStockRequest(
        @NotNull @Positive BigDecimal quantity,
        @NotBlank String reason
) {
}
