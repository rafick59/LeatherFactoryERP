package com.leatherfactoryerp.lots;

import java.math.BigDecimal;

public record LotBalanceResponse(ProductStage stage, ProductType productType, QualityGrade quality, int pieces, BigDecimal kilograms, BigDecimal squareFeet) {
    public static LotBalanceResponse from(LotQualityBalance b) {
        return new LotBalanceResponse(b.getStage(), b.getProductType(), b.getQuality(), b.getPieces(), b.getKilograms(), b.getSquareFeet());
    }
}
