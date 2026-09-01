package com.leatherfactoryerp.lots;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum PurchaseQuality {
    PREMIER("1ère"), DEUXIEME("2ème"), ECART("Écart");
    private final String label;
    PurchaseQuality(String label) { this.label = label; }
    public String getLabel() { return label; }
    public String toDisplay() { return label; }
    @JsonCreator public static PurchaseQuality fromApi(String value) {
        if (value == null) throw new IllegalArgumentException("Qualité d'achat obligatoire.");
        return switch (value.trim().toLowerCase()) {
            case "premier", "1ere", "1ère", "1er choix", "premier choix" -> PREMIER;
            case "deuxieme", "deuxième", "2eme", "2ème", "2eme choix", "2ème choix" -> DEUXIEME;
            case "ecart", "écart" -> ECART;
            default -> { try { yield valueOf(value.trim().toUpperCase()); } catch (IllegalArgumentException ex) { throw new IllegalArgumentException("Qualité d'achat invalide : " + value); } }
        };
    }
}
