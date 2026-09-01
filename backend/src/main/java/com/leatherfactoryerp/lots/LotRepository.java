package com.leatherfactoryerp.lots;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LotRepository extends JpaRepository<Lot, String> {
    List<Lot> findAllByOrderByCreatedAtDesc();

    List<Lot> findAllByStatus(LotStatus status);

    List<Lot> findTop8ByPurchaseAmountGreaterThanOrderByCreatedAtDesc(BigDecimal amount);

    List<Lot> findAllByPurchaseAmountGreaterThanAndReceptionDateBetweenOrderByReceptionDateDesc(
            BigDecimal amount, LocalDate from, LocalDate to);
}
