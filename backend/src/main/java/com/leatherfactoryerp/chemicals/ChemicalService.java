package com.leatherfactoryerp.chemicals;

import jakarta.transaction.Transactional;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ChemicalService {
    private final ChemicalProductRepository chemicalProductRepository;
    private final ChemicalStockMovementRepository stockMovementRepository;

    public ChemicalService(
            ChemicalProductRepository chemicalProductRepository,
            ChemicalStockMovementRepository stockMovementRepository
    ) {
        this.chemicalProductRepository = chemicalProductRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    @Transactional
    public List<ChemicalResponse> findChemicals() {
        return chemicalProductRepository.findAllByOrderByNameAsc().stream().map(ChemicalResponse::from).toList();
    }

    /** Catalogue de référence, en indiquant les produits déjà présents en stock. */
    @Transactional
    public List<CatalogEntryResponse> findCatalog() {
        return ChemicalCatalog.ENTRIES.stream()
                .map(entry -> CatalogEntryResponse.from(entry, chemicalProductRepository.existsById(entry.id())))
                .toList();
    }

    @Transactional
    public ChemicalResponse createChemical(CreateChemicalRequest request) {
        String name = request.name().trim();
        var entry = ChemicalCatalog.ENTRIES.stream()
                .filter(e -> e.name().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Le produit doit être choisi dans le catalogue chimique fourni."));
        var existing = chemicalProductRepository.findById(entry.id())
                .orElseGet(() -> chemicalProductRepository.findAllByOrderByNameAsc().stream()
                        .filter(c -> c.getName().equalsIgnoreCase(entry.name())).findFirst().orElse(null));
        if (existing != null) {
            throw new IllegalArgumentException("Ce produit chimique existe déjà dans le stock.");
        }
        var chemical = new ChemicalProduct(entry.id(), entry.name(), entry.unit(), java.math.BigDecimal.valueOf(150), java.math.BigDecimal.valueOf(20));
        chemicalProductRepository.save(chemical);
        stockMovementRepository.save(new ChemicalStockMovement(chemical, java.math.BigDecimal.valueOf(150), "Stock initial catalogue"));
        return ChemicalResponse.from(chemical);
    }

    @Transactional
    public ChemicalResponse addStock(String chemicalId, AddChemicalStockRequest request) {
        var chemical = chemicalProductRepository.findById(chemicalId)
                .orElseThrow(() -> new IllegalArgumentException("Produit chimique introuvable."));
        chemical.addStock(request.quantity());
        stockMovementRepository.save(new ChemicalStockMovement(
                chemical,
                request.quantity(),
                request.reason().trim()
        ));
        return ChemicalResponse.from(chemical);
    }
}
