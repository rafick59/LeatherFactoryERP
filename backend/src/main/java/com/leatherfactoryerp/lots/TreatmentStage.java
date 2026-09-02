package com.leatherfactoryerp.lots;

import java.util.List;

/**
 * Règle générale du flux : la sortie d'une étape est l'entrée de la suivante.
 *
 * <pre>
 * entrée Rivière  → sortie Rivière   (Wet Blue)
 * entrée Routanage → sortie Routanage (cuir routané)
 * entrée Finition  → sortie Finition  (cuir fini)
 * </pre>
 *
 * La Rivière et le Routanage passent au foulon et ne s'enregistrent qu'une fois par lot.
 * La Finition ne mobilise pas de foulon mais un outil, et se répète autant de fois que
 * le lot le demande : chaque passage a son opérateur et son outil.
 */
public enum TreatmentStage {
    RIVIERE, ROUTANAGE, FINITION;

    public ProductStage toProductStage() { return ProductStage.valueOf(name()); }

    public ProductType toProductType() {
        return switch (this) {
            case RIVIERE -> ProductType.WET_BLUE;
            case ROUTANAGE -> ProductType.CUIR_ROUTANE;
            case FINITION -> ProductType.CUIR_FINI;
        };
    }

    /** Étape dont provient la matière consommée. */
    public ProductStage previousProductStage() {
        return switch (this) {
            case RIVIERE -> ProductStage.RIVIERE;
            case ROUTANAGE -> ProductStage.RIVIERE;
            case FINITION -> ProductStage.ROUTANAGE;
        };
    }

    /** Statuts du lot depuis lesquels l'étape peut être lancée. */
    public List<LotStatus> allowedLotStatuses() {
        return switch (this) {
            case RIVIERE -> List.of(LotStatus.RECU);
            case ROUTANAGE -> List.of(LotStatus.RIVIERE);
            // Une finition supplémentaire repart d'un lot déjà fini.
            case FINITION -> List.of(LotStatus.ROUTANAGE, LotStatus.FINI);
        };
    }

    public LotStatus resultingLotStatus() {
        return switch (this) {
            case RIVIERE -> LotStatus.RIVIERE;
            case ROUTANAGE -> LotStatus.ROUTANAGE;
            case FINITION -> LotStatus.FINI;
        };
    }

    /** La Finition travaille à l'outil ; les deux autres étapes au foulon. */
    public boolean usesDrum() { return this != FINITION; }

    /** Seule la Finition peut être enregistrée plusieurs fois pour un même lot. */
    public boolean repeatable() { return this == FINITION; }

    public String label() {
        return switch (this) {
            case RIVIERE -> "Rivière";
            case ROUTANAGE -> "Routanage";
            case FINITION -> "Finition";
        };
    }
}
