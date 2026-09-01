package com.leatherfactoryerp.lots;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum HideKind {
    BOVIN("Bovin", "kg"),
    OVIN("Ovin", "piece"),
    CAPRIN("Caprin", "piece");

    private final String label;
    private final String purchaseUnit;
    HideKind(String label, String purchaseUnit) { this.label = label; this.purchaseUnit = purchaseUnit; }
    public String getLabel() { return label; }
    public String defaultPurchaseUnit() { return purchaseUnit; }
    public boolean isBovin() { return this == BOVIN; }
    public boolean isOvinOrCaprin() { return this != BOVIN; }
    @JsonValue public String apiValue() { return name(); }
    @JsonCreator public static HideKind fromApi(String value) {
        if (value == null) throw new IllegalArgumentException("Type de peau obligatoire.");
        try { return valueOf(value.trim().toUpperCase()); }
        catch (IllegalArgumentException ex) { throw new IllegalArgumentException("Type de peau invalide : " + value); }
    }
}
