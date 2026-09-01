package com.leatherfactoryerp.chemicals;

import java.math.BigDecimal;

public record ChemicalResponse(
        String id,
        String name,
        String unit,
        BigDecimal stock,
        BigDecimal minStock,
        boolean lowStock,
        String stage,
        String family,
        boolean catalogItem
) {
    public static ChemicalResponse from(ChemicalProduct chemical) {
        var meta = ChemicalCatalog.ENTRIES.stream().filter(e -> e.id().equals(chemical.getId())).findFirst().orElse(null);
        return new ChemicalResponse(
                chemical.getId(), chemical.getName(), chemical.getUnit(), chemical.getStock(), chemical.getMinStock(), chemical.isLowStock(),
                meta == null ? "AUTRE" : meta.stage(), meta == null ? "Produit personnalisé" : meta.family(), meta != null
        );
    }
}
