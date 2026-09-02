package com.leatherfactoryerp.lots;

import com.leatherfactoryerp.common.Branding;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Component;

/**
 * Fiche de production imprimable. Générée côté serveur pour rester identique
 * d'un poste à l'autre et reproductible des années plus tard.
 */
@Component
public class TreatmentSheetPdf {

    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");
    private static final float MARGIN = 48f;
    private static final float LINE = 16f;

    private final PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    public byte[] render(TreatmentSheetResponse sheet) {
        try (var document = new PDDocument(); var output = new ByteArrayOutputStream()) {
            var page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            float y = page.getMediaBox().getHeight() - MARGIN;
            float width = page.getMediaBox().getWidth() - 2 * MARGIN;

            try (var content = new PDPageContentStream(document, page)) {
                y = header(content, sheet, y, width);
                y = section(content, "Identification", y);
                y = field(content, "Lot", sheet.lotId(), "Espèce", sheet.hideKind().getLabel(), y);
                y = field(content, "Étape", sheet.stageLabel(), "État", sheet.statusLabel(), y);
                y = field(content, "Opérateur", sheet.operatorName(),
                        sheet.stage().usesDrum() ? "Foulon" : "Outil",
                        sheet.stage().usesDrum() ? sheet.drumNumber() : sheet.toolName(), y);

                y = section(content, "Durée", y - 6);
                y = field(content, "Début", moment(sheet.startedAt()), "Fin prévue", moment(sheet.expectedEndAt()), y);
                y = field(content, "Durée programmée", humanDuration(sheet.treatmentMinutes()),
                        "Fin réelle", sheet.completedAt() == null ? "—" : moment(sheet.completedAt()), y);

                y = section(content, "Paramètres d'entrée", y - 6);
                y = field(content, "Peaux en entrée", String.valueOf(sheet.inputPieces()),
                        "Poids traité", decimal(sheet.inputKilograms()) + " kg", y);
                y = field(content, "Eau", decimal(sheet.waterVolumeLitres()) + " L",
                        "Température début", decimal(sheet.temperatureStartC()) + " °C", y);
                y = field(content, "pH début", decimal(sheet.phStart()), "", "", y);

                y = section(content, "Résultats", y - 6);
                if (sheet.status() == TreatmentStatus.EN_COURS) {
                    y = note(content, "Traitement en cours : les résultats seront saisis à la fin du foulon.", y);
                    y = field(content, "Peaux en sortie", "..............", "Pertes", "..............", y);
                    y = field(content, "Température fin", ".............. °C", "pH fin", "..............", y);
                } else {
                    y = field(content, "Peaux en sortie", String.valueOf(sheet.outputPieces()),
                            "Pertes", String.valueOf(sheet.wastePieces()), y);
                    y = field(content, "Température fin", decimal(sheet.temperatureEndC()) + " °C",
                            "pH fin", decimal(sheet.phEnd()), y);
                }

                y = section(content, "Produits chimiques", y - 6);
                y = chemicals(content, sheet.chemicalUsages(), y);

                if (sheet.notes() != null && !sheet.notes().isBlank()) {
                    y = section(content, "Notes", y - 6);
                    y = note(content, sheet.notes(), y);
                }

                signatures(content, y - 18, width);
            }

            document.save(output);
            return output.toByteArray();
        } catch (IOException cause) {
            throw new UncheckedIOException("Génération de la fiche de production impossible.", cause);
        }
    }

    public String fileName(TreatmentSheetResponse sheet) {
        return "fiche-production-" + sheet.lotId() + "-" + sheet.stage().name().toLowerCase() + ".pdf";
    }

    private float header(PDPageContentStream content, TreatmentSheetResponse sheet, float y, float width) throws IOException {
        write(content, bold, 17, MARGIN, y, "Fiche de production");
        write(content, regular, 10, MARGIN, y - 16,
                Branding.COMPANY + " — " + sheet.stageLabel() + " — lot " + sheet.lotId());
        content.setLineWidth(0.8f);
        content.moveTo(MARGIN, y - 26);
        content.lineTo(MARGIN + width, y - 26);
        content.stroke();
        return y - 44;
    }

    private float section(PDPageContentStream content, String title, float y) throws IOException {
        write(content, bold, 10, MARGIN, y, title.toUpperCase());
        return y - LINE;
    }

    private float field(PDPageContentStream content, String leftLabel, String leftValue,
                        String rightLabel, String rightValue, float y) throws IOException {
        write(content, regular, 9, MARGIN, y, leftLabel);
        write(content, bold, 10, MARGIN + 110, y, leftValue);
        if (!rightLabel.isEmpty()) {
            write(content, regular, 9, MARGIN + 265, y, rightLabel);
            write(content, bold, 10, MARGIN + 380, y, rightValue);
        }
        return y - LINE;
    }

    private float chemicals(PDPageContentStream content, List<TreatmentSheetResponse.Usage> usages, float y) throws IOException {
        if (usages.isEmpty()) {
            return note(content, "Aucun produit chimique enregistré pour ce traitement.", y);
        }
        for (var usage : usages) {
            write(content, regular, 10, MARGIN, y, "•  " + usage.chemicalName());
            write(content, bold, 10, MARGIN + 300, y,
                    decimal(usage.quantity()) + " " + usage.unit());
            y -= LINE;
        }
        return y;
    }

    private float note(PDPageContentStream content, String text, float y) throws IOException {
        for (var line : wrap(text, 95)) {
            write(content, regular, 10, MARGIN, y, line);
            y -= LINE;
        }
        return y;
    }

    private void signatures(PDPageContentStream content, float y, float width) throws IOException {
        float half = width / 2;
        content.setLineWidth(0.6f);
        content.moveTo(MARGIN, y);
        content.lineTo(MARGIN + half - 20, y);
        content.moveTo(MARGIN + half + 20, y);
        content.lineTo(MARGIN + width, y);
        content.stroke();
        write(content, regular, 9, MARGIN, y - 12, "Signature opérateur");
        write(content, regular, 9, MARGIN + half + 20, y - 12, "Signature responsable production");
    }

    private void write(PDPageContentStream content, PDType1Font font, float size, float x, float y, String text)
            throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(x, y);
        content.showText(PdfText.winAnsi(text));
        content.endText();
    }

    private static List<String> wrap(String text, int width) {
        var lines = new java.util.ArrayList<String>();
        var current = new StringBuilder();
        for (var word : text.split("\\s+")) {
            if (current.length() + word.length() + 1 > width) {
                lines.add(current.toString());
                current.setLength(0);
            }
            if (!current.isEmpty()) current.append(' ');
            current.append(word);
        }
        if (!current.isEmpty()) lines.add(current.toString());
        return lines;
    }

    private static String moment(java.time.LocalDateTime value) {
        return value == null ? "—" : MOMENT.format(value);
    }

    private static String decimal(BigDecimal value) {
        return value == null ? "—" : value.stripTrailingZeros().toPlainString();
    }

    /** 2 jours 4 h 30 min plutôt que 3150 minutes. */
    static String humanDuration(int minutes) {
        int days = minutes / 1440;
        int hours = (minutes % 1440) / 60;
        int rest = minutes % 60;
        var parts = new java.util.ArrayList<String>();
        if (days > 0) parts.add(days + (days > 1 ? " jours" : " jour"));
        if (hours > 0) parts.add(hours + " h");
        if (rest > 0 || parts.isEmpty()) parts.add(rest + " min");
        return String.join(" ", parts);
    }
}
