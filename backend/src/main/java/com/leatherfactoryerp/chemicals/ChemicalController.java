package com.leatherfactoryerp.chemicals;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chemicals")
public class ChemicalController {
    private final ChemicalService chemicalService;

    public ChemicalController(ChemicalService chemicalService) {
        this.chemicalService = chemicalService;
    }

    @GetMapping
    public List<ChemicalResponse> findChemicals() {
        return chemicalService.findChemicals();
    }

    @GetMapping("/catalog")
    public List<CatalogEntryResponse> findCatalog() {
        return chemicalService.findCatalog();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChemicalResponse createChemical(@Valid @RequestBody CreateChemicalRequest request) {
        return chemicalService.createChemical(request);
    }

    @PostMapping("/{chemicalId}/stock")
    public ChemicalResponse addStock(
            @PathVariable String chemicalId,
            @Valid @RequestBody AddChemicalStockRequest request
    ) {
        return chemicalService.addStock(chemicalId, request);
    }
}
