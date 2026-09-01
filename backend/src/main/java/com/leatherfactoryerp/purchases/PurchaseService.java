package com.leatherfactoryerp.purchases;

import com.leatherfactoryerp.lots.Lot;
import com.leatherfactoryerp.lots.LotEvent;
import com.leatherfactoryerp.lots.LotEventRepository;
import com.leatherfactoryerp.lots.LotEventType;
import com.leatherfactoryerp.lots.LotRepository;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import org.springframework.stereotype.Service;

@Service
public class PurchaseService {

    private final LotRepository lotRepository;
    private final LotEventRepository lotEventRepository;
    private final SupplierRepository supplierRepository;

    public PurchaseService(
            LotRepository lotRepository,
            LotEventRepository lotEventRepository,
            SupplierRepository supplierRepository
    ) {
        this.lotRepository = lotRepository;
        this.lotEventRepository = lotEventRepository;
        this.supplierRepository = supplierRepository;
    }

    @Transactional
    public Lot createPurchase(CreatePurchaseRequest request) {
        boolean bovin = request.kind().isBovin();
        if (bovin && (request.kilograms() == null || request.kilograms().signum() <= 0)) {
            throw new IllegalArgumentException("Le poids (kg) est obligatoire pour les peaux bovines.");
        }
        if (bovin && request.pieces() > 0) {
            throw new IllegalArgumentException("Les peaux bovines sont achetées au kg uniquement.");
        }
        if (!bovin && request.pieces() <= 0) {
            throw new IllegalArgumentException("Le nombre de pièces est obligatoire pour les peaux ovin/caprin.");
        }
        if (!bovin && request.kilograms() != null && request.kilograms().signum() > 0) {
            throw new IllegalArgumentException("Les peaux ovin/caprin sont achetées à la pièce uniquement.");
        }

        BigDecimal quantity = bovin ? request.kilograms() : BigDecimal.valueOf(request.pieces());
        BigDecimal amount = quantity.multiply(request.unitPrice());

        var supplier = supplierRepository.findByName(request.supplier().trim())
                .orElseGet(() -> supplierRepository.save(new Supplier(request.supplier().trim(), null, null)));

        int year = Year.now().getValue();
        int sequence = (int) lotRepository.count() + 1;
        String nextId;
        do {
            nextId = "LOT-" + year + "-" + String.format("%03d", sequence++);
        } while (lotRepository.existsById(nextId));

        var lot = new Lot(
                nextId,
                supplier.getName(),
                request.kind(),
                LocalDate.now(),
                request.kilograms() == null ? BigDecimal.ZERO : request.kilograms(),
                request.pieces(),
                "Achat saisi depuis l'application"
        );
        lot.setPurchaseAmount(amount);
        lot.setPurchaseQuality(request.quality());
        // Lot uses an application-assigned ID, so Spring Data JPA may use merge().
        // Keep the managed instance returned by save() before creating dependent entities.
        lot = lotRepository.save(lot);

        lotEventRepository.save(new LotEvent(
                lot,
                LotEventType.RECEPTION,
                "Achat et tri initial",
                (bovin ? request.kilograms() + " kg" : request.pieces() + " pièces") + ", qualité " + request.quality().toDisplay() + ", " + request.supplier().trim()
        ));

        // open-in-view est désactivé : initialise explicitement la collection avant de quitter la transaction
        // afin que la conversion de la réponse n'entraîne pas de LazyInitializationException.
        lot.getBalances().size();
        return lot;
    }

    @Transactional
    public java.util.List<PurchaseResponse> findRecentPurchases() {
        return lotRepository.findTop8ByPurchaseAmountGreaterThanOrderByCreatedAtDesc(BigDecimal.ZERO)
                .stream().map(PurchaseResponse::from).toList();
    }
}
