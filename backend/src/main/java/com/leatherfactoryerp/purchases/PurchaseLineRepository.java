package com.leatherfactoryerp.purchases;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseLineRepository extends JpaRepository<PurchaseLine, UUID> {
    List<PurchaseLine> findAllByPurchase_Id(String purchaseId);
}
