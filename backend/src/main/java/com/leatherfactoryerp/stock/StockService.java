package com.leatherfactoryerp.stock;

import com.leatherfactoryerp.lots.LotQualityBalanceRepository;
import jakarta.transaction.Transactional;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class StockService {
    private final LotQualityBalanceRepository balanceRepository;

    public StockService(LotQualityBalanceRepository balanceRepository) {
        this.balanceRepository = balanceRepository;
    }

    /** Stock produit disponible : une ligne par lot, étape, type de produit et qualité. */
    @Transactional
    public List<ProductInventoryResponse> findProducts() {
        return balanceRepository.findAll().stream()
                .filter(balance -> !balance.empty())
                .map(ProductInventoryResponse::from)
                .toList();
    }
}
