package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.HideKind;
import com.leatherfactoryerp.lots.PurchaseQuality;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.ToIntFunction;

public record PurchaseResponse(
        String id,
        String supplier,
        HideKind kind,
        LocalDate date,
        int totalPieces,
        BigDecimal totalKilograms,
        BigDecimal totalAmount,
        List<LineResponse> lines
) {
    public record LineResponse(
            String id,
            PurchaseQuality quality,
            int pieces,
            BigDecimal kilograms,
            BigDecimal unitPrice,
            BigDecimal totalAmount,
            int allocatedPieces,
            int remainingPieces
    ) {}

    /** {@code allocatedPieces} indique combien de peaux de la ligne sont déjà parties en lot. */
    public static PurchaseResponse from(Purchase purchase, ToIntFunction<PurchaseLine> allocatedPieces) {
        var lines = purchase.getLines().stream().map(line -> {
            int allocated = allocatedPieces.applyAsInt(line);
            return new LineResponse(
                    line.getId().toString(), line.getQuality(), line.getPieces(), line.getKilograms(),
                    line.getUnitPrice(), line.getTotalAmount(), allocated, line.getPieces() - allocated);
        }).toList();
        return new PurchaseResponse(
                purchase.getId(), purchase.getSupplierName(), purchase.getHideKind(), purchase.getPurchaseDate(),
                purchase.totalPieces(), purchase.totalKilograms(), purchase.getTotalAmount(), lines);
    }
}
