package com.leatherfactoryerp.chemicals;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChemicalStockMovementRepository extends JpaRepository<ChemicalStockMovement, UUID> {
    boolean existsByChemical_Id(String chemicalId);
}
