package com.leatherfactoryerp.lots;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record QualityOutputRequest(
        @NotNull QualityGrade quality,
        @PositiveOrZero int pieces,
        @PositiveOrZero BigDecimal kilograms,
        @PositiveOrZero BigDecimal squareFeet
) {}
