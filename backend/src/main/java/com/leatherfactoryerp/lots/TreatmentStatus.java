package com.leatherfactoryerp.lots;

public enum TreatmentStatus {
    /** Fiche ouverte : les paramètres d'entrée sont saisis, les résultats sont attendus. */
    EN_COURS("En cours"),
    /** Résultats saisis : le lot a franchi l'étape. */
    TERMINE("Terminé");

    private final String label;

    TreatmentStatus(String label) { this.label = label; }

    public String getLabel() { return label; }
}
