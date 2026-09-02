package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.LotDossierPdf;
import com.leatherfactoryerp.lots.LotResponse;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/lots")
public class LotCompositionController {
    private final LotCompositionService lotCompositionService;
    private final LotDossierService lotDossierService;
    private final LotDossierPdf lotDossierPdf;

    public LotCompositionController(
            LotCompositionService lotCompositionService,
            LotDossierService lotDossierService,
            LotDossierPdf lotDossierPdf
    ) {
        this.lotCompositionService = lotCompositionService;
        this.lotDossierService = lotDossierService;
        this.lotDossierPdf = lotDossierPdf;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LotResponse composeLot(@Valid @RequestBody ComposeLotRequest request) {
        return lotCompositionService.composeLot(request);
    }

    /** Réceptions et fournisseurs à l'origine d'un lot. */
    @GetMapping("/{lotId}/composition")
    public LotCompositionResponse composition(@PathVariable String lotId) {
        return lotCompositionService.findComposition(lotId);
    }

    /** Dossier complet du lot : composition, étapes, chimie, stock et journal. */
    @GetMapping("/{lotId}/dossier.pdf")
    public ResponseEntity<byte[]> dossier(@PathVariable String lotId) {
        var dossier = lotDossierService.assemble(lotId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(lotDossierPdf.fileName(dossier)).toString())
                .body(lotDossierPdf.render(dossier));
    }
}
