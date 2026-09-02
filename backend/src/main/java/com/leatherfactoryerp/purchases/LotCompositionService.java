package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.HideKind;
import com.leatherfactoryerp.lots.Lot;
import com.leatherfactoryerp.lots.LotEvent;
import com.leatherfactoryerp.lots.LotEventRepository;
import com.leatherfactoryerp.lots.LotEventType;
import com.leatherfactoryerp.lots.LotRepository;
import com.leatherfactoryerp.lots.LotResponse;
import com.leatherfactoryerp.lots.PurchaseQuality;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Mise en lots : l'étape entre la réception fournisseur et la production.
 * Un lot ne regroupe que des peaux de même espèce et de même qualité, prélevées sur une ou
 * plusieurs lignes d'achat. Une ligne d'achat peut à l'inverse alimenter plusieurs lots.
 */
@Service
public class LotCompositionService {

    private final PurchaseLineRepository purchaseLineRepository;
    private final LotAllocationRepository allocationRepository;
    private final LotRepository lotRepository;
    private final LotEventRepository lotEventRepository;

    public LotCompositionService(
            PurchaseLineRepository purchaseLineRepository,
            LotAllocationRepository allocationRepository,
            LotRepository lotRepository,
            LotEventRepository lotEventRepository
    ) {
        this.purchaseLineRepository = purchaseLineRepository;
        this.allocationRepository = allocationRepository;
        this.lotRepository = lotRepository;
        this.lotEventRepository = lotEventRepository;
    }

    @Transactional
    public LotResponse composeLot(ComposeLotRequest request) {
        record Planned(PurchaseLine line, int pieces, BigDecimal kilograms) {}

        var planned = new ArrayList<Planned>();
        HideKind kind = null;
        PurchaseQuality quality = null;

        for (var allocation : request.allocations()) {
            var line = purchaseLineRepository.findById(parseId(allocation.lineId()))
                    .orElseThrow(() -> new IllegalArgumentException("Réception introuvable : " + allocation.lineId()));

            if (kind == null) {
                kind = line.getPurchase().getHideKind();
                quality = line.getQuality();
            }
            if (line.getPurchase().getHideKind() != kind) {
                throw new IllegalArgumentException("Un lot ne peut regrouper qu'une seule espèce de peau.");
            }
            if (line.getQuality() != quality) {
                throw new IllegalArgumentException("Un lot ne peut regrouper qu'une seule qualité d'achat.");
            }

            int remaining = line.getPieces() - allocationRepository.allocatedPieces(line.getId());
            if (allocation.pieces() > remaining) {
                throw new IllegalArgumentException(
                        "La réception " + line.getPurchase().getId() + " ne dispose plus que de "
                                + remaining + " peau(x) en qualité " + line.getQuality().toDisplay() + ".");
            }
            planned.add(new Planned(line, allocation.pieces(), proratedKilograms(line, allocation)));
        }

        int pieces = planned.stream().mapToInt(Planned::pieces).sum();
        BigDecimal kilograms = planned.stream().map(Planned::kilograms).reduce(BigDecimal.ZERO, BigDecimal::add);
        String suppliers = String.join(", ", new LinkedHashSet<>(
                planned.stream().map(item -> item.line().getPurchase().getSupplierName()).toList()));

        var lot = new Lot(
                nextLotId(), suppliers, kind, LocalDate.now(), kilograms, pieces,
                request.notes() == null ? "" : request.notes().trim());
        lot.setPurchaseQuality(quality);
        // Le lot porte un identifiant applicatif : on conserve l'instance gérée renvoyée par save().
        lot = lotRepository.save(lot);

        BigDecimal amount = BigDecimal.ZERO;
        for (var item : planned) {
            var allocation = new LotAllocation(lot, item.line(), item.pieces(), item.kilograms());
            allocationRepository.save(allocation);
            amount = amount.add(allocation.getAmount());
        }
        lot.setPurchaseAmount(amount);

        lotEventRepository.save(new LotEvent(
                lot, LotEventType.RECEPTION, "Mise en lot",
                planned.size() + " réception(s) : " + pieces + " peaux"
                        + (kilograms.signum() > 0 ? ", " + kilograms.stripTrailingZeros().toPlainString() + " kg" : "")
                        + ", qualité " + quality.toDisplay() + " — " + suppliers + "."));

        // open-in-view est désactivé : la collection est initialisée avant de quitter la transaction.
        lot.getBalances().size();
        return LotResponse.from(lot);
    }

    @Transactional
    public LotCompositionResponse findComposition(String lotId) {
        if (!lotRepository.existsById(lotId)) {
            throw new IllegalArgumentException("Lot introuvable.");
        }
        return LotCompositionResponse.from(lotId, allocationRepository.findAllByLot_IdOrderByCreatedAtAsc(lotId));
    }

    /** Le poids affecté suit la proportion de peaux prélevées, sauf si l'atelier l'a précisé. */
    private static BigDecimal proratedKilograms(PurchaseLine line, ComposeLotRequest.Allocation allocation) {
        if (allocation.kilograms() != null && allocation.kilograms().signum() > 0) {
            return allocation.kilograms();
        }
        if (line.getPieces() == 0 || line.getKilograms().signum() == 0) {
            return BigDecimal.ZERO;
        }
        return line.getKilograms()
                .multiply(BigDecimal.valueOf(allocation.pieces()))
                .divide(BigDecimal.valueOf(line.getPieces()), 3, java.math.RoundingMode.HALF_UP);
    }

    private static UUID parseId(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Réception introuvable : " + value);
        }
    }

    private String nextLotId() {
        int year = Year.now().getValue();
        int sequence = (int) lotRepository.count() + 1;
        String candidate;
        do {
            candidate = "LOT-" + year + "-" + String.format("%03d", sequence++);
        } while (lotRepository.existsById(candidate));
        return candidate;
    }
}
