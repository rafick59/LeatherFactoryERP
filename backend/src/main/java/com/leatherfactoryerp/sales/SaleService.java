package com.leatherfactoryerp.sales;

import com.leatherfactoryerp.auth.AuthException;
import com.leatherfactoryerp.lots.LotEvent;
import com.leatherfactoryerp.lots.LotEventRepository;
import com.leatherfactoryerp.lots.LotEventType;
import com.leatherfactoryerp.lots.LotRepository;
import com.leatherfactoryerp.lots.LotStatus;
import com.leatherfactoryerp.lots.LotQualityBalanceRepository;
import jakarta.transaction.Transactional;
import java.time.Year;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SaleService {
    private final SaleRepository saleRepository;
    private final LotRepository lotRepository;
    private final ClientRepository clientRepository;
    private final LotEventRepository lotEventRepository;
    private final LotQualityBalanceRepository balanceRepository;

    public SaleService(SaleRepository saleRepository, LotRepository lotRepository, ClientRepository clientRepository,
                       LotEventRepository lotEventRepository, LotQualityBalanceRepository balanceRepository) {
        this.saleRepository = saleRepository; this.lotRepository = lotRepository; this.clientRepository = clientRepository;
        this.lotEventRepository = lotEventRepository; this.balanceRepository = balanceRepository;
    }

    @Transactional public List<Sale> findSales() { return saleRepository.findAllByOrderBySaleDateDesc(); }

    @Transactional
    public Sale createSale(CreateSaleRequest request) {
        var lot = lotRepository.findById(request.lotId().trim()).orElseThrow(() -> new AuthException("Lot introuvable.", 404));
        if (lot.getStatus() == LotStatus.RECU) throw new IllegalArgumentException("Un lot non traité ne peut pas être vendu.");
        var balance = balanceRepository.findAllByLot_IdAndStage(lot.getId(), request.stage()).stream()
                .filter(b -> b.getQuality() == request.quality() && !b.empty()).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Aucun stock disponible pour cette qualité et cette étape."));
        SaleUnit unit = SaleUnit.forProduct(lot.getHideKind(), request.stage());
        balance.sell(request.quantity(), unit);
        balanceRepository.save(balance);

        String clientName = request.client().trim();
        var client = clientName.isEmpty() ? null : clientRepository.findByName(clientName).orElseGet(() -> clientRepository.save(new Client(clientName, null, null)));
        String nextId = "VTE-" + Year.now().getValue() + "-" + String.format("%03d", saleRepository.count() + 1);
        var sale = new Sale(nextId, lot, client, request.stage(), request.quality(), unit, request.quantity(), request.unitPrice());
        saleRepository.save(sale);
        lotEventRepository.save(new LotEvent(lot, LotEventType.SALE, "Vente de produit",
                clientName + ", " + request.quantity() + " " + unit.getValue() + ", qualité " + request.quality().name() + ", étape " + request.stage().name() + "."));
        return sale;
    }

}
