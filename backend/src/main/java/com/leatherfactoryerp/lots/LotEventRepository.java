package com.leatherfactoryerp.lots;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LotEventRepository extends JpaRepository<LotEvent, UUID> {
    List<LotEvent> findTop8ByOrderByOccurredAtDesc();

    List<LotEvent> findTop20ByEventTypeOrderByOccurredAtDesc(LotEventType eventType);

    List<LotEvent> findAllByLot_IdOrderByOccurredAtAsc(String lotId);
}
