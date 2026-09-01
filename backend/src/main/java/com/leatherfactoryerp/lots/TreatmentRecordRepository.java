package com.leatherfactoryerp.lots;

import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TreatmentRecordRepository extends JpaRepository<TreatmentRecord, UUID> {
    boolean existsByLot_IdAndStage(String lotId, TreatmentStage stage);

    List<TreatmentRecord> findAllByLot_IdOrderByStartedAtAsc(String lotId);
}
