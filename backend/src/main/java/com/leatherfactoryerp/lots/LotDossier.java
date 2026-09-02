package com.leatherfactoryerp.lots;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Tout ce qu'un lot a traversé, rassemblé pour l'impression : sa composition,
 * chaque étape avec ses paramètres et sa chimie, le stock obtenu et le journal.
 */
public record LotDossier(
        String lotId,
        HideKind hideKind,
        LotStatus status,
        PurchaseQuality purchaseQuality,
        LocalDate receptionDate,
        int receivedPieces,
        BigDecimal receivedWeightKg,
        List<String> suppliers,
        List<Origin> origins,
        List<Balance> balances,
        LotHistoryResponse history
) {
    /** Réception d'origine ayant alimenté le lot. */
    public record Origin(String purchaseId, String supplier, String quality, int pieces, BigDecimal kilograms) {}

    /** Stock disponible pour ce lot, par étape et qualité. */
    public record Balance(String stage, String productType, String quality, int pieces, BigDecimal kilograms, BigDecimal squareFeet) {}
}
