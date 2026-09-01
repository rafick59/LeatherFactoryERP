package com.leatherfactoryerp.lots;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record ChemicalUsageRequest(
        @NotBlank String chemicalId,
        @NotNull @Positive BigDecimal quantity
) {
}
