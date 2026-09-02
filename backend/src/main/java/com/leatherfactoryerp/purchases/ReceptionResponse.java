package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.HideKind;
import com.leatherfactoryerp.lots.PurchaseQuality;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Ligne d'achat encore disponible pour la mise en lots : le reliquat non encore affecté.
 * C'est l'unité que l'atelier sélectionne, pas l'achat entier.
 */
public record ReceptionResponse(
        String lineId,
        String purchaseId,
        String supplier,
        HideKind kind,
        PurchaseQuality quality,
        LocalDate date,
        int remainingPieces,
        BigDecimal remainingKilograms
) {
    public static ReceptionResponse from(PurchaseLine line, int allocatedPieces) {
        int remainingPieces = line.getPieces() - allocatedPieces;
        // Le poids restant suit la proportion de peaux encore disponibles.
        BigDecimal remainingKilograms = line.getPieces() == 0
                ? BigDecimal.ZERO
                : line.getKilograms()
                    .multiply(BigDecimal.valueOf(remainingPieces))
                    .divide(BigDecimal.valueOf(line.getPieces()), 3, java.math.RoundingMode.HALF_UP);
        return new ReceptionResponse(
                line.getId().toString(),
                line.getPurchase().getId(),
                line.getPurchase().getSupplierName(),
                line.getPurchase().getHideKind(),
                line.getQuality(),
                line.getPurchase().getPurchaseDate(),
                remainingPieces,
                remainingKilograms);
    }
}
