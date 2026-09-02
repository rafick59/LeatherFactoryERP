package com.leatherfactoryerp.purchases;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LotAllocationRepository extends JpaRepository<LotAllocation, UUID> {
    List<LotAllocation> findAllByLot_IdOrderByCreatedAtAsc(String lotId);

    List<LotAllocation> findAllByPurchaseLine_Id(UUID purchaseLineId);

    /** Peaux déjà affectées à un lot pour la ligne donnée. */
    @Query("select coalesce(sum(a.pieces), 0) from LotAllocation a where a.purchaseLine.id = :lineId")
    int allocatedPieces(UUID lineId);
}
