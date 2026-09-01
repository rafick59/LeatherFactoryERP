package com.leatherfactoryerp.sales;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SaleRepository extends JpaRepository<Sale, String> {
    List<Sale> findAllByOrderBySaleDateDesc();

    List<Sale> findByLot_Id(String lotId);

    List<Sale> findAllBySaleDateBetweenOrderBySaleDateDesc(Instant from, Instant to);
}
