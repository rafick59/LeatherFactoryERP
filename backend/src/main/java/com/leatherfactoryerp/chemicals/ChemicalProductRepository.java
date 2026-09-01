package com.leatherfactoryerp.chemicals;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ChemicalProductRepository extends JpaRepository<ChemicalProduct, String> {
    List<ChemicalProduct> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    @Query("select chemical from ChemicalProduct chemical where chemical.stock <= chemical.minStock order by chemical.name")
    List<ChemicalProduct> findLowStock();
}
