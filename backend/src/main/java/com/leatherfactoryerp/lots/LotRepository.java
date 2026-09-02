package com.leatherfactoryerp.lots;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LotRepository extends JpaRepository<Lot, String> {
    List<Lot> findAllByOrderByCreatedAtDesc();

    List<Lot> findAllByStatus(LotStatus status);
}
