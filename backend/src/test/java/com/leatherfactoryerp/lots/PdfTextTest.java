package com.leatherfactoryerp.lots;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import com.leatherfactoryerp.chemicals.ChemicalCatalog;
import java.io.IOException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

class PdfTextTest {

    @Test
    void transposeLesIndicesEtExposantsUnicode() {
        assertEquals("Ca(OH)2", PdfText.winAnsi("Ca(OH)₂"));
        assertEquals("Na2CO3", PdfText.winAnsi("Na₂CO₃"));
        assertEquals("(NH4)2SO4", PdfText.winAnsi("(NH₄)₂SO₄"));
    }

    @Test
    void conserveLesAccentsEtLExposantDeuxDuPiedCarre() {
        // ² (U+00B2) appartient au Latin-1 : il doit survivre tel quel.
        assertEquals("Surface en pi² mesurée", PdfText.winAnsi("Surface en pi² mesurée"));
    }

    @Test
    void remplaceLaPonctuationTypographique() {
        assertEquals("l'atelier \"3\" - 22 -> 28 ...", PdfText.winAnsi("l’atelier “3” — 22 → 28 …"));
    }

    /**
     * Garde-fou : tout nom du catalogue chimique doit pouvoir être tracé.
     * Une formule non transposée faisait échouer la génération du dossier de lot.
     */
    @Test
    void toutLeCatalogueChimiqueEstImprimable() throws IOException {
        try (var document = new PDDocument()) {
            var page = new PDPage();
            document.addPage(page);
            var font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            try (var content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(font, 10);
                content.newLineAtOffset(20, 20);
                for (var entry : ChemicalCatalog.ENTRIES) {
                    String texte = PdfText.winAnsi(entry.name() + " - " + entry.family());
                    assertDoesNotThrow(() -> content.showText(texte), "nom non imprimable : " + entry.name());
                }
                content.endText();
            }
        }
    }
}
