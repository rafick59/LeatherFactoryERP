package com.leatherfactoryerp.sales;

import com.fasterxml.jackson.annotation.JsonValue;
import com.leatherfactoryerp.lots.HideKind;
import com.leatherfactoryerp.lots.ProductStage;

public enum SaleUnit {
    KG("kg", "kg"),
    PIECE("piece", "pièce"),
    DOUZAINE("douzaine", "douzaine"),
    PIED_CARRE("pied_carre", "pi²");

    private final String value;
    private final String label;
    SaleUnit(String value, String label) { this.value = value; this.label = label; }
    @JsonValue public String getValue() { return value; }
    public String getLabel() { return label; }

    public static SaleUnit forProduct(HideKind kind, ProductStage stage) {
        return stage == ProductStage.RIVIERE && !kind.isBovin() ? PIECE : PIED_CARRE;
    }
}
