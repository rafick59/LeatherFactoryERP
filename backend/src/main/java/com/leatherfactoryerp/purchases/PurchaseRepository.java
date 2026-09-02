package com.leatherfactoryerp.purchases;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseRepository extends JpaRepository<Purchase, String> {
    List<Purchase> findAllByOrderByPurchaseDateDescCreatedAtDesc();

    List<Purchase> findAllByPurchaseDateBetweenOrderByPurchaseDateDesc(LocalDate from, LocalDate to);
}
