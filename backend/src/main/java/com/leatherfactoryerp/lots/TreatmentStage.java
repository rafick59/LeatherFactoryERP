package com.leatherfactoryerp.lots;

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
    public ProductStage previousProductStage() {
        return switch (this) {
            case RIVIERE -> ProductStage.RIVIERE;
            case ROUTANAGE -> ProductStage.RIVIERE;
            case FINITION -> ProductStage.ROUTANAGE;
        };
    }
    public LotStatus requiredLotStatus() {
        return switch (this) {
            case RIVIERE -> LotStatus.RECU;
            case ROUTANAGE -> LotStatus.RIVIERE;
            case FINITION -> LotStatus.ROUTANAGE;
        };
    }
    public LotStatus resultingLotStatus() {
        return switch (this) {
            case RIVIERE -> LotStatus.RIVIERE;
            case ROUTANAGE -> LotStatus.ROUTANAGE;
            case FINITION -> LotStatus.FINI;
        };
    }
    public String label() {
        return switch (this) {
            case RIVIERE -> "Rivière";
            case ROUTANAGE -> "Routanage";
            case FINITION -> "Finition";
        };
    }
}
