package com.leatherfactoryerp.sales;

import com.leatherfactoryerp.lots.ProductStage;
import com.leatherfactoryerp.lots.QualityGrade;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CreateSaleRequest(
        @NotBlank String lotId,
        @NotBlank String client,
        @NotNull ProductStage stage,
        @NotNull QualityGrade quality,
        @Positive BigDecimal quantity,
        @Positive BigDecimal unitPrice
) {
}