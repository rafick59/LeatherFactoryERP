package com.leatherfactoryerp.accounting;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** Charges d'exploitation saisies par le département comptabilité. */
public enum ExpenseCategory {
    SALAIRES("Salaires et charges sociales"),
    ENERGIE("Énergie (électricité, gaz, eau)"),
    PRODUITS_CHIMIQUES("Produits chimiques"),
    MAINTENANCE("Maintenance et pièces"),
    TRANSPORT("Transport et logistique"),
    LOYER("Loyer et locaux"),
    TAXES("Impôts et taxes"),
    AUTRE("Autre charge");

    private final String label;

    ExpenseCategory(String label) { this.label = label; }

    @JsonValue
    public String apiValue() { return name(); }

    public String getLabel() { return label; }

    @JsonCreator
    public static ExpenseCategory fromApi(String value) {
        if (value == null) throw new IllegalArgumentException("Catégorie de charge obligatoire.");
        try { return valueOf(value.trim().toUpperCase()); }
        catch (IllegalArgumentException ex) { throw new IllegalArgumentException("Catégorie de charge invalide."); }
    }
}
