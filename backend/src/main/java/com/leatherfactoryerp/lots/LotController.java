package com.leatherfactoryerp.lots;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class LotController {
    private final LotService lotService;
    private final TreatmentSheetPdf treatmentSheetPdf;

    public LotController(LotService lotService, TreatmentSheetPdf treatmentSheetPdf) {
        this.lotService = lotService;
        this.treatmentSheetPdf = treatmentSheetPdf;
    }

    @GetMapping("/lots")
    public List<LotResponse> findLots() {
        return lotService.findLots();
    }

    @GetMapping("/lots/{lotId}/history")
    public LotHistoryResponse history(@PathVariable String lotId) {
        return lotService.findHistory(lotId);
    }

    /** Premier temps : ouvre la fiche de production. */
    @PostMapping("/lots/{lotId}/treatments")
    @ResponseStatus(HttpStatus.CREATED)
    public TreatmentSheetResponse startTreatment(
            @PathVariable String lotId,
            @Valid @RequestBody StartTreatmentRequest request
    ) {
        return lotService.startTreatment(lotId, request);
    }

    /** Fiches encore ouvertes, en attente de résultats. */
    @GetMapping("/treatments/pending")
    public List<TreatmentSheetResponse> findPendingSheets() {
        return lotService.findPendingSheets();
    }

    @GetMapping("/treatments/{treatmentId}")
    public TreatmentSheetResponse findSheet(@PathVariable UUID treatmentId) {
        return lotService.findSheet(treatmentId);
    }

    /** Fiche imprimable, disponible dès l'ouverture du traitement. */
    @GetMapping("/treatments/{treatmentId}/sheet.pdf")
    public ResponseEntity<byte[]> downloadSheet(@PathVariable UUID treatmentId) {
        var sheet = lotService.findSheet(treatmentId);
        var pdf = treatmentSheetPdf.render(sheet);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(treatmentSheetPdf.fileName(sheet)).toString())
                .body(pdf);
    }

    /** Second temps : enregistre les résultats et fait avancer le lot. */
    @PutMapping("/treatments/{treatmentId}/results")
    public TreatmentSheetResponse recordResults(
            @PathVariable UUID treatmentId,
            @Valid @RequestBody RecordResultsRequest request
    ) {
        return lotService.recordResults(treatmentId, request);
    }
}
