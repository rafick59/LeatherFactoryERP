package com.leatherfactoryerp.notifications;

import com.leatherfactoryerp.chemicals.ChemicalProductRepository;
import com.leatherfactoryerp.common.BusinessCalendar;
import com.leatherfactoryerp.lots.TreatmentRecordRepository;
import com.leatherfactoryerp.lots.TreatmentStatus;
import com.leatherfactoryerp.notifications.NotificationResponse.NotificationDestination;
import com.leatherfactoryerp.notifications.NotificationResponse.NotificationSeverity;
import jakarta.transaction.Transactional;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final ChemicalProductRepository chemicalProductRepository;
    private final TreatmentRecordRepository treatmentRecordRepository;

    public NotificationService(
            ChemicalProductRepository chemicalProductRepository,
            TreatmentRecordRepository treatmentRecordRepository
    ) {
        this.chemicalProductRepository = chemicalProductRepository;
        this.treatmentRecordRepository = treatmentRecordRepository;
    }

    /**
     * Deux familles de notifications : les traitements dont le foulon est arrivé à son terme
     * et qui attendent leurs résultats, puis les alertes de stock chimique.
     * Les fiches à compléter passent en premier : ce sont elles qui bloquent la production.
     */
    @Transactional
    public List<NotificationResponse> findNotifications() {
        var notifications = new ArrayList<NotificationResponse>();
        LocalDateTime now = LocalDateTime.now(BusinessCalendar.ZONE);

        for (var treatment : treatmentRecordRepository.findAllByStatusOrderByExpectedEndAtAsc(TreatmentStatus.EN_COURS)) {
            boolean finished = !treatment.getExpectedEndAt().isAfter(now);
            notifications.add(new NotificationResponse(
                    "treatment-" + treatment.getId(),
                    finished ? "Traitement terminé" : "Traitement en cours",
                    finished
                            ? treatment.getStage().label() + " du lot " + treatment.getLot().getId()
                                + " : le foulon est terminé, saisissez les résultats."
                            : treatment.getStage().label() + " du lot " + treatment.getLot().getId()
                                + " : fin prévue dans " + remaining(now, treatment.getExpectedEndAt()) + ".",
                    NotificationDestination.TREATMENT_SHEET,
                    treatment.getId().toString(),
                    treatment.getExpectedEndAt().atZone(BusinessCalendar.ZONE).toInstant(),
                    finished ? NotificationSeverity.WARNING : NotificationSeverity.INFO));
        }

        chemicalProductRepository.findLowStock().forEach(chemical -> notifications.add(new NotificationResponse(
                "chemical-low-" + chemical.getId(),
                "Alerte de stock chimique",
                chemical.getName() + " : " + chemical.getStock() + " " + chemical.getUnit()
                        + " disponibles (seuil " + chemical.getMinStock() + ").",
                NotificationDestination.CHEMICALS,
                null,
                null,
                NotificationSeverity.WARNING)));

        return notifications;
    }

    private static String remaining(LocalDateTime now, LocalDateTime end) {
        long minutes = Duration.between(now, end).toMinutes();
        long days = minutes / 1440;
        long hours = (minutes % 1440) / 60;
        long rest = minutes % 60;
        var parts = new ArrayList<String>();
        if (days > 0) parts.add(days + (days > 1 ? " jours" : " jour"));
        if (hours > 0) parts.add(hours + " h");
        if (rest > 0 || parts.isEmpty()) parts.add(rest + " min");
        return String.join(" ", parts);
    }
}
