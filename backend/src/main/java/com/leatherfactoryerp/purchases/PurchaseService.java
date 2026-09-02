package com.leatherfactoryerp.purchases;

import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.HashSet;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PurchaseService {

    private final PurchaseRepository purchaseRepository;
    private final PurchaseLineRepository purchaseLineRepository;
    private final LotAllocationRepository allocationRepository;
    private final SupplierRepository supplierRepository;

    public PurchaseService(
            PurchaseRepository purchaseRepository,
            PurchaseLineRepository purchaseLineRepository,
            LotAllocationRepository allocationRepository,
            SupplierRepository supplierRepository
    ) {
        this.purchaseRepository = purchaseRepository;
        this.purchaseLineRepository = purchaseLineRepository;
        this.allocationRepository = allocationRepository;
        this.supplierRepository = supplierRepository;
    }

    /**
     * Enregistre une réception fournisseur et sa répartition par qualité.
     * L'achat n'appartient à aucun lot : ses lignes seront ensuite réparties par l'atelier.
     */
    @Transactional
    public PurchaseResponse createPurchase(CreatePurchaseRequest request) {
        var qualities = new HashSet<>();
        for (var line : request.lines()) {
            if (!qualities.add(line.quality())) {
                throw new IllegalArgumentException("La qualité " + line.quality().toDisplay() + " est saisie deux fois.");
            }
            // Le poids est relevé pour toutes les espèces ; seule la facturation diffère,
            // au kilogramme pour le bovin et à la pièce pour l'ovin et le caprin.
            BigDecimal kilograms = line.kilograms() == null ? BigDecimal.ZERO : line.kilograms();
            if (kilograms.signum() <= 0) {
                throw new IllegalArgumentException(
                        "Le poids est obligatoire pour chaque qualité reçue (" + line.quality().toDisplay() + ").");
            }
        }

        var supplier = supplierRepository.findByName(request.supplier().trim())
                .orElseGet(() -> supplierRepository.save(new Supplier(request.supplier().trim(), null, null)));

        var purchase = new Purchase(nextPurchaseId(), supplier.getName(), request.kind(), LocalDate.now());
        for (var line : request.lines()) {
            purchase.addLine(new PurchaseLine(
                    purchase,
                    line.quality(),
                    line.pieces(),
                    line.kilograms() == null ? BigDecimal.ZERO : line.kilograms(),
                    line.unitPrice()));
        }
        purchaseRepository.save(purchase);
        return PurchaseResponse.from(purchase, line -> 0);
    }

    @Transactional
    public List<PurchaseResponse> findPurchases() {
        return purchaseRepository.findAllByOrderByPurchaseDateDescCreatedAtDesc()
                .stream()
                .map(purchase -> PurchaseResponse.from(purchase, this::allocatedPieces))
                .toList();
    }

    /** Reliquats disponibles pour la mise en lots, ligne d'achat par ligne d'achat. */
    @Transactional
    public List<ReceptionResponse> findAvailableReceptions() {
        return purchaseLineRepository.findAll().stream()
                .map(line -> ReceptionResponse.from(line, allocatedPieces(line)))
                .filter(reception -> reception.remainingPieces() > 0)
                .sorted(java.util.Comparator
                        .comparing(ReceptionResponse::date)
                        .thenComparing(ReceptionResponse::purchaseId))
                .toList();
    }

    private int allocatedPieces(PurchaseLine line) {
        return allocationRepository.allocatedPieces(line.getId());
    }

    private String nextPurchaseId() {
        int year = Year.now().getValue();
        int sequence = (int) purchaseRepository.count() + 1;
        String candidate;
        do {
            candidate = "ACH-" + year + "-" + String.format("%03d", sequence++);
        } while (purchaseRepository.existsById(candidate));
        return candidate;
    }
}
