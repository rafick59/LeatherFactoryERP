package com.leatherfactoryerp.purchases;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.List;

public record ComposeLotRequest(
        @NotEmpty(message = "Sélectionnez au moins une réception.") List<@Valid Allocation> allocations,
        String notes
) {
    /** Quantité prélevée sur une ligne d'achat pour constituer le lot. */
    public record Allocation(
            @NotBlank String lineId,
            @Positive(message = "Indiquez le nombre de peaux à affecter.") int pieces,
            @PositiveOrZero BigDecimal kilograms
    ) {}
}
