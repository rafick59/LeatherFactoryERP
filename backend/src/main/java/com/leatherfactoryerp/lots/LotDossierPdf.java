package com.leatherfactoryerp.lots;

import com.leatherfactoryerp.common.Branding;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Component;

/**
 * Dossier de production d'un lot : sa composition, chaque étape franchie avec ses
 * paramètres et sa chimie, le stock obtenu et le journal complet. Imprimé à la
 * clôture de chaque étape pour accompagner physiquement le lot dans l'atelier.
 */
@Component
public class LotDossierPdf {

    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final float MARGIN = 44f;
    private static final float LINE = 14f;
    private static final float BOTTOM = 60f;

    private final PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private final PDType1Font italic = new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE);

    public byte[] render(LotDossier dossier) {
        try (var document = new PDDocument(); var output = new ByteArrayOutputStream()) {
            var writer = new Writer(document);

            writer.title("Dossier de production",
                    Branding.COMPANY + " — lot " + dossier.lotId() + " — " + dossier.hideKind().getLabel());

            writer.section("Identification");
            writer.pair("Lot", dossier.lotId(), "Espèce", dossier.hideKind().getLabel());
            writer.pair("Statut", dossier.status().name(), "Qualité d'achat",
                    dossier.purchaseQuality() == null ? "—" : dossier.purchaseQuality().toDisplay());
            writer.pair("Mise en lot", dossier.receptionDate().format(DAY),
                    "Reçu", dossier.receivedPieces() + " peaux / " + decimal(dossier.receivedWeightKg()) + " kg");

            writer.section("Composition — " + String.join(", ", dossier.suppliers()));
            if (dossier.origins().isEmpty()) {
                writer.note("Aucune réception rattachée.");
            } else {
                for (var origin : dossier.origins()) {
                    writer.bullet(origin.purchaseId() + " · " + origin.supplier() + " · qualité " + origin.quality(),
                            origin.pieces() + " peaux · " + decimal(origin.kilograms()) + " kg");
                }
            }

            writer.section("Étapes de production");
            if (dossier.history().treatments().isEmpty()) {
                writer.note("Aucune étape enregistrée.");
            }
            for (var treatment : dossier.history().treatments()) {
                writer.stage(TreatmentStage.valueOf(treatment.stage()).label(),
                        "TERMINE".equals(treatment.status()) ? "Terminé" : "En cours");
                boolean auFoulon = TreatmentStage.valueOf(treatment.stage()).usesDrum();
                writer.pair("Opérateur", treatment.operatorName(),
                        auFoulon ? "Foulon" : "Outil",
                        auFoulon ? treatment.drumNumber() : treatment.toolName());
                writer.pair("Début", moment(treatment.startedAt()),
                        "Fin", treatment.completedAt() == null
                                ? "prévue " + moment(treatment.expectedEndAt())
                                : moment(treatment.completedAt()));
                writer.pair("Durée", humanDuration(treatment.treatmentMinutes()),
                        "Poids traité", decimal(treatment.inputKilograms()) + " kg");
                writer.pair("Entrée", treatment.inputPieces() + " peaux",
                        "Sortie / pertes", nullable(treatment.outputPieces()) + " / " + nullable(treatment.wastePieces()));
                writer.pair("Température", decimal(treatment.temperatureStartC()) + " → " + decimal(treatment.temperatureEndC()) + " °C",
                        "pH", decimal(treatment.phStart()) + " → " + decimal(treatment.phEnd()));
                writer.pair("Eau", decimal(treatment.waterVolumeLitres()) + " L", "", "");
                if (!treatment.chemicalUsages().isEmpty()) {
                    writer.label("Produits chimiques");
                    for (var usage : treatment.chemicalUsages()) {
                        writer.bullet(usage.chemicalName(), decimal(usage.quantity()) + " " + usage.unit());
                    }
                }
                if (treatment.notes() != null && !treatment.notes().isBlank()) {
                    writer.label("Notes");
                    writer.note(treatment.notes());
                }
            }

            writer.section("Stock du lot");
            if (dossier.balances().isEmpty()) {
                writer.note("Aucun stock disponible pour ce lot.");
            } else {
                for (var balance : dossier.balances()) {
                    writer.bullet(balance.stage() + " · " + balance.productType() + " · qualité " + balance.quality(),
                            balance.pieces() + " peaux · " + decimal(balance.kilograms()) + " kg · "
                                    + decimal(balance.squareFeet()) + " pi2");
                }
            }

            writer.section("Journal du lot");
            for (var event : dossier.history().events()) {
                writer.event(event.occurredAt() == null ? "" : MOMENT.format(
                        event.occurredAt().atZone(com.leatherfactoryerp.common.BusinessCalendar.ZONE).toLocalDateTime()),
                        event.title(), event.description());
            }

            writer.close();
            document.save(output);
            return output.toByteArray();
        } catch (IOException cause) {
            throw new UncheckedIOException("Génération du dossier de lot impossible.", cause);
        }
    }

    public String fileName(LotDossier dossier) {
        return "dossier-" + dossier.lotId() + ".pdf";
    }

    /** Écrit le document ligne à ligne et ouvre une page dès que le bas est atteint. */
    private final class Writer {
        private final PDDocument document;
        private PDPageContentStream content;
        private float y;
        private float width;

        Writer(PDDocument document) throws IOException {
            this.document = document;
            newPage();
        }

        private void newPage() throws IOException {
            if (content != null) content.close();
            var page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            width = page.getMediaBox().getWidth() - 2 * MARGIN;
            y = page.getMediaBox().getHeight() - MARGIN;
            content = new PDPageContentStream(document, page);
        }

        private void ensure(float needed) throws IOException {
            if (y - needed < BOTTOM) newPage();
        }

        void title(String heading, String subtitle) throws IOException {
            write(bold, 17, MARGIN, y, heading);
            write(regular, 10, MARGIN, y - 16, subtitle);
            content.setLineWidth(0.8f);
            content.moveTo(MARGIN, y - 26);
            content.lineTo(MARGIN + width, y - 26);
            content.stroke();
            y -= 46;
        }

        void section(String heading) throws IOException {
            ensure(3 * LINE);
            y -= 6;
            write(bold, 10, MARGIN, y, heading.toUpperCase());
            content.setLineWidth(0.4f);
            content.moveTo(MARGIN, y - 5);
            content.lineTo(MARGIN + width, y - 5);
            content.stroke();
            y -= LINE + 4;
        }

        void stage(String name, String status) throws IOException {
            ensure(4 * LINE);
            y -= 4;
            write(bold, 11, MARGIN, y, name);
            write(italic, 9, MARGIN + 120, y, "(" + status + ")");
            y -= LINE + 2;
        }

        void label(String text) throws IOException {
            ensure(2 * LINE);
            write(italic, 9, MARGIN + 8, y, text);
            y -= LINE;
        }

        void pair(String leftLabel, String leftValue, String rightLabel, String rightValue) throws IOException {
            ensure(LINE);
            write(regular, 9, MARGIN + 8, y, leftLabel);
            write(bold, 9.5f, MARGIN + 108, y, leftValue);
            if (!rightLabel.isEmpty()) {
                write(regular, 9, MARGIN + 270, y, rightLabel);
                write(bold, 9.5f, MARGIN + 370, y, rightValue);
            }
            y -= LINE;
        }

        void bullet(String text, String value) throws IOException {
            ensure(LINE);
            write(regular, 9.5f, MARGIN + 14, y, "- " + text);
            write(bold, 9.5f, MARGIN + 360, y, value);
            y -= LINE;
        }

        void note(String text) throws IOException {
            for (var line : wrap(text, 108)) {
                ensure(LINE);
                write(regular, 9.5f, MARGIN + 14, y, line);
                y -= LINE;
            }
        }

        void event(String moment, String title, String description) throws IOException {
            ensure(2 * LINE);
            write(regular, 8.5f, MARGIN + 8, y, moment);
            write(bold, 9.5f, MARGIN + 100, y, title);
            y -= LINE - 3;
            for (var line : wrap(description, 92)) {
                ensure(LINE);
                write(regular, 9, MARGIN + 100, y, line);
                y -= LINE - 2;
            }
            y -= 4;
        }

        private void write(PDType1Font font, float size, float x, float baseline, String text) throws IOException {
            content.beginText();
            content.setFont(font, size);
            content.newLineAtOffset(x, baseline);
            content.showText(PdfText.winAnsi(text));
            content.endText();
        }

        void close() throws IOException {
            if (content != null) content.close();
        }
    }

    private static List<String> wrap(String text, int width) {
        var lines = new ArrayList<String>();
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

    private static String nullable(Integer value) {
        return value == null ? "—" : String.valueOf(value);
    }

    private static String decimal(BigDecimal value) {
        return value == null ? "—" : value.stripTrailingZeros().toPlainString();
    }

    static String humanDuration(int minutes) {
        int days = minutes / 1440;
        int hours = (minutes % 1440) / 60;
        int rest = minutes % 60;
        var parts = new ArrayList<String>();
        if (days > 0) parts.add(days + (days > 1 ? " jours" : " jour"));
        if (hours > 0) parts.add(hours + " h");
        if (rest > 0 || parts.isEmpty()) parts.add(rest + " min");
        return String.join(" ", parts);
    }
}
