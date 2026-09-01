package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.HideKind;
import com.leatherfactoryerp.lots.PurchaseQuality;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record CreatePurchaseRequest(
        @NotBlank String supplier,
        @NotNull HideKind kind,
        @NotNull PurchaseQuality quality,
        @PositiveOrZero int pieces,
        @PositiveOrZero BigDecimal kilograms,
        @Positive BigDecimal unitPrice
) {}
