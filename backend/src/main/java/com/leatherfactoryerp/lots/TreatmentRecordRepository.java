package com.leatherfactoryerp.lots;

import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TreatmentRecordRepository extends JpaRepository<TreatmentRecord, UUID> {
    boolean existsByLot_IdAndStage(String lotId, TreatmentStage stage);

    boolean existsByLot_IdAndStatus(String lotId, TreatmentStatus status);

    List<TreatmentRecord> findAllByLot_IdOrderByStartedAtAsc(String lotId);

    List<TreatmentRecord> findAllByStatusOrderByExpectedEndAtAsc(TreatmentStatus status);

    long countByStatus(TreatmentStatus status);
}
