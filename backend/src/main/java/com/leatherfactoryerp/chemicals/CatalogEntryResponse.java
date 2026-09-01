package com.leatherfactoryerp.chemicals;

/** Entrée du catalogue chimique de référence, avec son étape et sa famille. */
public record CatalogEntryResponse(String id, String name, String unit, String stage, String family, boolean inStock) {
    public static CatalogEntryResponse from(ChemicalCatalog.Entry entry, boolean inStock) {
        return new CatalogEntryResponse(entry.id(), entry.name(), entry.unit(), entry.stage(), entry.family(), inStock);
    }
}
