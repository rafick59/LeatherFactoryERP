package com.leatherfactoryerp.notifications;

import com.leatherfactoryerp.chemicals.ChemicalProductRepository;
import com.leatherfactoryerp.lots.LotEventRepository;
import com.leatherfactoryerp.lots.LotEventType;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.List;
import com.leatherfactoryerp.notifications.NotificationResponse.NotificationDestination;
import com.leatherfactoryerp.notifications.NotificationResponse.NotificationSeverity;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final ChemicalProductRepository chemicalProductRepository;
    private final LotEventRepository lotEventRepository;

    public NotificationService(ChemicalProductRepository chemicalProductRepository, LotEventRepository lotEventRepository) {
        this.chemicalProductRepository = chemicalProductRepository;
        this.lotEventRepository = lotEventRepository;
    }

    @Transactional
    public List<NotificationResponse> findNotifications() {
        var notifications = new ArrayList<NotificationResponse>();
        chemicalProductRepository.findLowStock().forEach(chemical -> notifications.add(new NotificationResponse(
                "chemical-low-" + chemical.getId(),
                "Alerte de stock chimique",
                chemical.getName() + " : " + chemical.getStock() + " " + chemical.getUnit()
                        + " disponibles (seuil " + chemical.getMinStock() + ").",
                NotificationDestination.CHEMICALS,
                null,
                NotificationSeverity.WARNING
        )));
        lotEventRepository.findTop20ByEventTypeOrderByOccurredAtDesc(LotEventType.TREATMENT_COMPLETED)
                .forEach(event -> notifications.add(new NotificationResponse(
                        "treatment-completed-" + event.getId(),
                        "Traitement terminé",
                        event.getTitle() + " pour le lot " + event.getLot().getId() + ".",
                        NotificationDestination.PRODUCTION,
                        event.getOccurredAt(),
                        NotificationSeverity.INFO
                )));
        return notifications;
    }
}
