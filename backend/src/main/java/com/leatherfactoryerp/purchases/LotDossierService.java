package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.LotDossier;
import com.leatherfactoryerp.lots.LotQualityBalanceRepository;
import com.leatherfactoryerp.lots.LotRepository;
import com.leatherfactoryerp.lots.LotService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

/**
 * Assemble le dossier complet d'un lot. Il vit dans {@code purchases} parce que la
 * composition — donc les fournisseurs d'origine — n'est connue que des répartitions.
 */
@Service
public class LotDossierService {

    private final LotRepository lotRepository;
    private final LotService lotService;
    private final LotQualityBalanceRepository balanceRepository;
    private final LotAllocationRepository allocationRepository;

    public LotDossierService(
            LotRepository lotRepository,
            LotService lotService,
            LotQualityBalanceRepository balanceRepository,
            LotAllocationRepository allocationRepository
    ) {
        this.lotRepository = lotRepository;
        this.lotService = lotService;
        this.balanceRepository = balanceRepository;
        this.allocationRepository = allocationRepository;
    }

    @Transactional
    public LotDossier assemble(String lotId) {
        var lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new IllegalArgumentException("Lot introuvable."));

        var origins = allocationRepository.findAllByLot_IdOrderByCreatedAtAsc(lotId).stream()
                .map(allocation -> new LotDossier.Origin(
                        allocation.getPurchaseLine().getPurchase().getId(),
                        allocation.getPurchaseLine().getPurchase().getSupplierName(),
                        allocation.getPurchaseLine().getQuality().toDisplay(),
                        allocation.getPieces(),
                        allocation.getKilograms()))
                .toList();

        var suppliers = origins.stream().map(LotDossier.Origin::supplier).distinct().toList();

        var balances = balanceRepository.findAllByLot_Id(lotId).stream()
                .filter(balance -> !balance.empty())
                .map(balance -> new LotDossier.Balance(
                        balance.getStage().name(),
                        balance.getProductType().name(),
                        balance.getQuality().name(),
                        balance.getPieces(),
                        balance.getKilograms(),
                        balance.getSquareFeet()))
                .toList();

        return new LotDossier(
                lot.getId(),
                lot.getHideKind(),
                lot.getStatus(),
                lot.getPurchaseQuality(),
                lot.getReceptionDate(),
                lot.getReceivedPieces(),
                lot.getReceivedWeightKg(),
                suppliers.isEmpty() ? java.util.List.of(lot.getSupplierName()) : suppliers,
                origins,
                balances,
                lotService.findHistory(lotId));
    }
}
