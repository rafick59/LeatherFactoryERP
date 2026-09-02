package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.HideKind;
import com.leatherfactoryerp.lots.PurchaseQuality;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.List;

public record CreatePurchaseRequest(
        @NotBlank String supplier,
        @NotNull HideKind kind,
        @NotEmpty(message = "Renseignez au moins une qualité.") List<@Valid Line> lines
) {
    /** Une qualité reçue : sa quantité et son prix propre. */
    public record Line(
            @NotNull PurchaseQuality quality,
            @Positive(message = "Le nombre de peaux est obligatoire.") int pieces,
            @PositiveOrZero BigDecimal kilograms,
            @Positive BigDecimal unitPrice
    ) {}
}
