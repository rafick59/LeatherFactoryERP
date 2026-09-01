package com.leatherfactoryerp.lots;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LotQualityBalanceRepository extends JpaRepository<LotQualityBalance, UUID> {
    List<LotQualityBalance> findAllByLot_Id(String lotId);
    List<LotQualityBalance> findAllByLot_IdAndStage(String lotId, ProductStage stage);
}
