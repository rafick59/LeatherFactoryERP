package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.HideKind;
import com.leatherfactoryerp.lots.PurchaseQuality;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PurchaseResponse(
        String lotId,
        String supplier,
        HideKind kind,
        PurchaseQuality quality,
        LocalDate date,
        BigDecimal kilograms,
        int pieces,
        BigDecimal unitPrice,
        BigDecimal totalAmount
) {
    public static PurchaseResponse from(com.leatherfactoryerp.lots.Lot lot) {
        boolean bovin = lot.getHideKind().isBovin();
        BigDecimal quantity = bovin ? lot.getReceivedWeightKg() : BigDecimal.valueOf(lot.getReceivedPieces());
        BigDecimal unitPrice = quantity.signum() == 0 ? BigDecimal.ZERO : lot.getPurchaseAmount().divide(quantity, 6, java.math.RoundingMode.HALF_UP);
        return new PurchaseResponse(
                lot.getId(), lot.getSupplierName(), lot.getHideKind(), lot.getPurchaseQuality(), lot.getReceptionDate(),
                lot.getReceivedWeightKg(), lot.getReceivedPieces(), unitPrice, lot.getPurchaseAmount());
    }
}
