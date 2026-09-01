package com.leatherfactoryerp.lots;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record LotResponse(
        String id, String supplierName, HideKind hideKind, LotStatus status, LocalDate receptionDate,
        BigDecimal receivedWeightKg, int receivedPieces, com.leatherfactoryerp.lots.PurchaseQuality purchaseQuality, String drumNumber, String notes,
        List<LotBalanceResponse> balances
) {
    public static LotResponse from(Lot lot) {
        return new LotResponse(lot.getId(), lot.getSupplierName(), lot.getHideKind(), lot.getStatus(), lot.getReceptionDate(),
                lot.getReceivedWeightKg(), lot.getReceivedPieces(),
                lot.getPurchaseQuality(),
                lot.getDrumNumber(), lot.getNotes(),
                lot.getBalances().stream().map(LotBalanceResponse::from).toList());
    }
}

