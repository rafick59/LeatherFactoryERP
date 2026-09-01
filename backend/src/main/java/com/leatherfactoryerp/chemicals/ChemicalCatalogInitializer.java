package com.leatherfactoryerp.chemicals;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ChemicalCatalogInitializer {
    private final ChemicalProductRepository repository;
    private final ChemicalStockMovementRepository movementRepository;

    public ChemicalCatalogInitializer(ChemicalProductRepository repository, ChemicalStockMovementRepository movementRepository) {
        this.repository = repository;
        this.movementRepository = movementRepository;
    }

    @PostConstruct
    @Transactional
    public void seedCatalog() {
        for (ChemicalCatalog.Entry entry : ChemicalCatalog.ENTRIES) {
            var existing = repository.findById(entry.id()).orElse(null);
            if (existing == null) {
                existing = repository.findAllByOrderByNameAsc().stream()
                        .filter(c -> c.getName().equalsIgnoreCase(entry.name())).findFirst().orElse(null);
            }
            if (existing == null) {
                existing = new ChemicalProduct(entry.id(), entry.name(), entry.unit(), java.math.BigDecimal.valueOf(150), java.math.BigDecimal.valueOf(20));
                repository.save(existing);
                movementRepository.save(new ChemicalStockMovement(existing, java.math.BigDecimal.valueOf(150), "Stock initial catalogue"));
            } else if (!movementRepository.existsByChemical_Id(existing.getId())) {
                existing.initializeDefaults(java.math.BigDecimal.valueOf(150), java.math.BigDecimal.valueOf(20));
                repository.save(existing);
                movementRepository.save(new ChemicalStockMovement(existing, java.math.BigDecimal.valueOf(150), "Stock initial catalogue"));
            }
        }
    }
}
