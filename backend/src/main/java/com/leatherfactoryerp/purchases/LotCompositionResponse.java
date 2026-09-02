package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.PurchaseQuality;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Composition d'un lot : les réceptions qui l'ont constitué, et donc les fournisseurs impliqués.
 * L'atelier a besoin de savoir d'où viennent les peaux qu'il s'apprête à traiter.
 */
public record LotCompositionResponse(
        String lotId,
        int totalPieces,
        BigDecimal totalKilograms,
        List<String> suppliers,
        List<Origin> origins
) {
    public record Origin(
            String purchaseId,
            String supplier,
            PurchaseQuality quality,
            LocalDate purchaseDate,
            int pieces,
            BigDecimal kilograms
    ) {}

    public static LotCompositionResponse from(String lotId, List<LotAllocation> allocations) {
        var origins = allocations.stream()
                .map(allocation -> {
                    var line = allocation.getPurchaseLine();
                    return new Origin(
                            line.getPurchase().getId(),
                            line.getPurchase().getSupplierName(),
                            line.getQuality(),
                            line.getPurchase().getPurchaseDate(),
                            allocation.getPieces(),
                            allocation.getKilograms());
                })
                .toList();
        return new LotCompositionResponse(
                lotId,
                origins.stream().mapToInt(Origin::pieces).sum(),
                origins.stream().map(Origin::kilograms).reduce(BigDecimal.ZERO, BigDecimal::add),
                origins.stream().map(Origin::supplier).distinct().toList(),
                origins);
    }
}
