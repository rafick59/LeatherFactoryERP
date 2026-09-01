package com.leatherfactoryerp.lots;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/lots")
public class LotController {
    private final LotService lotService;

    public LotController(LotService lotService) {
        this.lotService = lotService;
    }

    @GetMapping
    public List<LotResponse> findLots() {
        return lotService.findLots();
    }

    @GetMapping("/{lotId}/history")
    public LotHistoryResponse history(@PathVariable String lotId) {
        return lotService.findHistory(lotId);
    }

    @PostMapping("/{lotId}/treatments")
    public LotResponse completeTreatment(
            @PathVariable String lotId,
            @Valid @RequestBody CompleteTreatmentRequest request
    ) {
        return lotService.completeTreatment(lotId, request);
    }
}
