package com.leatherfactoryerp.lots;

/**
 * Prépare un texte pour les polices Standard 14 de PDFBox, limitées à WinAnsi.
 *
 * <p>Le catalogue chimique est plein de formules écrites en Unicode — Ca(OH)₂, Na₂CO₃,
 * (NH₄)₂SO₄ — dont les indices ne sont pas encodables : sans transposition, la génération
 * du PDF échoue en cours de route. Plutôt qu'une liste de remplacements tenue à la main,
 * tout caractère hors WinAnsi est transposé ou écarté.
 */
final class PdfText {

    private PdfText() {
    }

    static String winAnsi(String text) {
        if (text == null || text.isEmpty()) return "";
        var out = new StringBuilder(text.length());
        text.codePoints().forEach(codePoint -> out.append(transpose(codePoint)));
        return out.toString();
    }

    private static String transpose(int codePoint) {
        // Indices ₀-₉ et exposants ⁰ ⁴-⁹ : ramenés au chiffre correspondant.
        if (codePoint >= 0x2080 && codePoint <= 0x2089) return String.valueOf((char) ('0' + codePoint - 0x2080));
        if (codePoint == 0x2070) return "0";
        if (codePoint >= 0x2074 && codePoint <= 0x2079) return String.valueOf((char) ('0' + codePoint - 0x2070));

        return switch (codePoint) {
            case '\n', '\r', '\t' -> " ";
            case 0x2018, 0x2019 -> "'";          // guillemets simples typographiques
            case 0x201C, 0x201D -> "\"";         // guillemets doubles typographiques
            case 0x2013, 0x2014 -> "-";          // tirets demi-cadratin et cadratin
            case 0x2026 -> "...";                // points de suspension
            case 0x2192 -> "->";                 // flèche
            case 0x00A0, 0x202F, 0x2009 -> " ";  // espaces insécables et fines
            default -> encodable(codePoint) ? Character.toString(codePoint) : "";
        };
    }

    /** WinAnsi couvre l'ASCII imprimable et le supplément Latin-1. */
    private static boolean encodable(int codePoint) {
        return (codePoint >= 0x20 && codePoint <= 0x7E) || (codePoint >= 0xA0 && codePoint <= 0xFF);
    }
}
