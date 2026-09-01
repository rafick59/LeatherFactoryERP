package com.leatherfactoryerp.chemicals;

import java.util.List;

/** Canonical tannery chemical catalogue supplied for the ERP.
 *  Inventory is persisted in chemical_products; this catalogue provides
 *  reusable product/stage metadata without duplicating it in the database.
 */
public final class ChemicalCatalog {
    public record Entry(String id, String name, String unit, String stage, String family) {}

    public static final List<Entry> ENTRIES = List.of(
        e("CH-SOAK-BORRON-SAF", "Borron SAF", "kg", "DESSALAGE_TREMPAGE", "Mouillant / tensioactif"),
        e("CH-SOAK-TERGITOL", "Tergitol", "kg", "DESSALAGE_TREMPAGE", "Mouillant / tensioactif"),
        e("CH-SOAK-DERMCLEAN", "Dermclean", "kg", "DESSALAGE_TREMPAGE", "Mouillant / tensioactif"),
        e("CH-SOAK-BUSAN-30WB", "Busan 30WB", "kg", "DESSALAGE_TREMPAGE", "Bactéricide"),
        e("CH-SOAK-BUSAN-40", "Busan 40", "kg", "DESSALAGE_TREMPAGE", "Bactéricide"),
        e("CH-SOAK-MOLLESCAL-BW", "Mollescal BW", "kg", "DESSALAGE_TREMPAGE", "Bactéricide"),
        e("CH-SOAK-SODIUM-CARBONATE", "Carbonate de sodium (Na₂CO₃)", "kg", "DESSALAGE_TREMPAGE", "Alcalin"),
        e("CH-SOAK-SODIUM-HYDROXIDE", "Soude caustique (NaOH)", "kg", "DESSALAGE_TREMPAGE", "Alcalin"),

        e("CH-LIME-SODIUM-SULFIDE", "Sulfure de sodium (Na₂S)", "kg", "EPILAGE_PELANAGE", "Réducteur"),
        e("CH-LIME-SODIUM-HYDROSULFIDE", "Hydrosulfure de sodium (NaHS)", "kg", "EPILAGE_PELANAGE", "Réducteur"),
        e("CH-LIME-CALCIUM-HYDROXIDE", "Chaux éteinte (Ca(OH)₂)", "kg", "EPILAGE_PELANAGE", "Alcalin / gonflant"),
        e("CH-LIME-ERGOREAL", "Ergoreal", "kg", "EPILAGE_PELANAGE", "Auxiliaire de pelanage"),
        e("CH-LIME-MOLLESCAL-AS", "Mollescal AS", "kg", "EPILAGE_PELANAGE", "Auxiliaire de pelanage"),

        e("CH-DELIME-AMMONIUM-SULFATE", "Sulfate d’ammonium ((NH₄)₂SO₄)", "kg", "DECHAULAGE_CONFITAGE", "Déchaulant"),
        e("CH-DELIME-AMMONIUM-CHLORIDE", "Chlorure d’ammonium (NH₄Cl)", "kg", "DECHAULAGE_CONFITAGE", "Déchaulant"),
        e("CH-DELIME-CO2", "Dioxyde de carbone (CO₂)", "kg", "DECHAULAGE_CONFITAGE", "Déchaulant sans azote"),
        e("CH-DELIME-LACTIC-ACID", "Acide lactique", "kg", "DECHAULAGE_CONFITAGE", "Acide organique"),
        e("CH-BATING-OROPON-ON", "Oropon ON", "kg", "DECHAULAGE_CONFITAGE", "Enzyme / confitage"),
        e("CH-BATING-OROPON-G", "Oropon G", "kg", "DECHAULAGE_CONFITAGE", "Enzyme / confitage"),

        e("CH-DEGREASE-EUSAPON-OD", "Eusapon OD", "kg", "DEGRAISSAGE", "Dégraissant"),
        e("CH-DEGREASE-TERGITOL-15-S-9", "Tergitol 15-S-9", "kg", "DEGRAISSAGE", "Dégraissant"),
        e("CH-DEGREASE-BORRON-T", "Borron T", "kg", "DEGRAISSAGE", "Dégraissant"),
        e("CH-DEGREASE-TERGIMUREX", "Tergimurex", "kg", "DEGRAISSAGE", "Dégraissant"),
        e("CH-DEGREASE-KEROSENE", "Kérosène", "kg", "DEGRAISSAGE", "Solvant"),
        e("CH-DEGREASE-WHITE-SPIRIT", "White-spirit", "kg", "DEGRAISSAGE", "Solvant"),

        e("CH-PICKLE-SALT", "Chlorure de sodium (NaCl)", "kg", "PICKLAGE", "Sel"),
        e("CH-PICKLE-SULFURIC-ACID", "Acide sulfurique", "kg", "PICKLAGE", "Acide"),
        e("CH-PICKLE-FORMIC-ACID", "Acide formique", "kg", "PICKLAGE", "Acide / fixateur de teinture"),

        e("CH-TAN-CHROMOSAL-B", "Chromosal B", "kg", "TANNAGE", "Tannage chrome"),
        e("CH-TAN-CROMENO", "Cromeno", "kg", "TANNAGE", "Tannage chrome"),
        e("CH-TAN-MAGNESIUM-OXIDE", "Oxyde de magnésium (MgO)", "kg", "TANNAGE", "Basification"),
        e("CH-TAN-SODIUM-BICARBONATE", "Bicarbonate de sodium (NaHCO₃)", "kg", "TANNAGE", "Basification"),
        e("CH-TAN-QUEBRACHO", "Extrait de Quebracho", "kg", "TANNAGE", "Tannage végétal"),
        e("CH-TAN-MIMOSA", "Extrait de Mimosa", "kg", "TANNAGE", "Tannage végétal"),
        e("CH-TAN-CHESTNUT", "Extrait de Châtaignier", "kg", "TANNAGE", "Tannage végétal"),
        e("CH-TAN-RELUGAN-GT", "Relugan GT", "kg", "TANNAGE", "Wet-White"),

        e("CH-NEUTRAL-SODIUM-FORMATE", "Formiate de sodium", "kg", "NEUTRALISATION", "Neutralisant"),
        e("CH-NEUTRAL-SODIUM-ACETATE", "Acétate de sodium", "kg", "NEUTRALISATION", "Neutralisant"),
        e("CH-NEUTRAL-SODIUM-BICARBONATE", "Bicarbonate de sodium", "kg", "NEUTRALISATION", "Neutralisant"),
        e("CH-NEUTRAL-TANIGAN-PAK", "Tanigan Pak", "kg", "NEUTRALISATION", "Neutralisant de pénétration"),

        e("CH-RETAN-TANIGAN-OS", "Tanigan OS", "kg", "RETANNAGE", "Syntan"),
        e("CH-RETAN-TANIGAN-CU", "Tanigan CU", "kg", "RETANNAGE", "Syntan"),
        e("CH-RETAN-BASYNTAN", "Basyntan", "kg", "RETANNAGE", "Syntan"),
        e("CH-RETAN-RELUGAN-RE", "Relugan RE", "kg", "RETANNAGE", "Résine"),
        e("CH-RETAN-ACRYLIC-RESIN", "Résine acrylique", "kg", "RETANNAGE", "Résine"),
        e("CH-RETAN-DICYANDIAMIDE", "Résine de dicyandiamide", "kg", "RETANNAGE", "Résine"),
        e("CH-RETAN-MAGNOPAL", "Magnopal", "kg", "RETANNAGE", "Polymère de comblement"),

        e("CH-DYE-LUGANIL", "Luganil", "kg", "TEINTURE", "Colorant acide / anionique"),
        e("CH-DYE-SELLASET", "Sellaset", "kg", "TEINTURE", "Colorant acide / anionique"),
        e("CH-DYE-INODERME", "Inoderme", "kg", "TEINTURE", "Colorant acide / anionique"),
        e("CH-DYE-CORODERM", "Coroderm", "kg", "TEINTURE", "Colorant direct"),

        e("CH-FATLIQ-LIPODERM-SF", "Lipoderm Liquor SF", "kg", "NOURRITURE", "Huile synthétique sulfonée"),
        e("CH-FATLIQ-CORIPOL-BZ", "Coripol BZ", "kg", "NOURRITURE", "Huile synthétique sulfonée"),
        e("CH-FATLIQ-LIPODERM-AF", "Lipoderm Liquor AF", "kg", "NOURRITURE", "Huile naturelle modifiée"),
        e("CH-FATLIQ-DENSODRIN", "Densodrin", "kg", "NOURRITURE", "Graisse / imperméabilisation"),
        e("CH-FATLIQ-LUBRITAN", "Lubritan", "kg", "NOURRITURE", "Graisse / imperméabilisation"),

        e("CH-FINISH-BAYDERM-COLOR", "Bayderm Color", "kg", "FINISSAGE", "Pigment"),
        e("CH-FINISH-PRIMAL", "Primal", "kg", "FINISSAGE", "Liant / résine acrylique"),
        e("CH-FINISH-BAYDERM-BOTTOM", "Bayderm Bottom", "kg", "FINISSAGE", "Liant / résine acrylique"),
        e("CH-FINISH-ASTACIN", "Astacin", "kg", "FINISSAGE", "Dispersion polyuréthane"),
        e("CH-FINISH-AQUADERM", "Aquaderm Finish", "kg", "FINISSAGE", "Laque / fixateur"),
        e("CH-FINISH-MATTOL", "Mattol", "kg", "FINISSAGE", "Agent de toucher"),
        e("CH-FINISH-TOUCH-AGENT", "Touch Agent", "kg", "FINISSAGE", "Agent de toucher")
    );

    private static Entry e(String id, String name, String unit, String stage, String family) {
        return new Entry(id, name, unit, stage, family);
    }

    private ChemicalCatalog() {}
}
