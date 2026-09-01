package com.leatherfactoryerp.stock;

import com.leatherfactoryerp.lots.HideKind;
import com.leatherfactoryerp.lots.LotQualityBalance;
import com.leatherfactoryerp.lots.ProductStage;
import com.leatherfactoryerp.lots.ProductType;
import com.leatherfactoryerp.lots.QualityGrade;
import java.math.BigDecimal;

public record ProductInventoryResponse(
        String lotId,
        HideKind hideKind,
        ProductStage stage,
        ProductType productType,
        QualityGrade quality,
        int pieces,
        BigDecimal kilograms,
        BigDecimal squareFeet,
        boolean vendable
) {
    public static ProductInventoryResponse from(LotQualityBalance b){
        return new ProductInventoryResponse(b.getLot().getId(), b.getLot().getHideKind(), b.getStage(),
                b.getProductType(), b.getQuality(), b.getPieces(), b.getKilograms(), b.getSquareFeet(), !b.empty());
    }
}
