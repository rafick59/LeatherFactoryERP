package com.leatherfactoryerp.notifications;

import com.leatherfactoryerp.auth.AppUser;
import com.leatherfactoryerp.auth.AppUserRepository;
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
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final ChemicalProductRepository chemicalProductRepository;
    private final TreatmentRecordRepository treatmentRecordRepository;
    private final NotificationReadRepository notificationReadRepository;
    private final AppUserRepository userRepository;

    public NotificationService(
            ChemicalProductRepository chemicalProductRepository,
            TreatmentRecordRepository treatmentRecordRepository,
            NotificationReadRepository notificationReadRepository,
            AppUserRepository userRepository
    ) {
        this.chemicalProductRepository = chemicalProductRepository;
        this.treatmentRecordRepository = treatmentRecordRepository;
        this.notificationReadRepository = notificationReadRepository;
        this.userRepository = userRepository;
    }

    /**
     * Notifications de l'utilisateur courant, chacune marquée lue ou non pour lui.
     *
     * <p>Au passage, les lectures dont la notification a disparu sont supprimées : un
     * traitement clôturé ou un stock réapprovisionné ne reviendra jamais sous la même clé.
     */
    @Transactional
    public List<NotificationResponse> findNotifications(String username) {
        AppUser user = requireUser(username);
        List<NotificationResponse> notifications = buildNotifications();

        Set<String> keys = notifications.stream().map(NotificationResponse::id).collect(Collectors.toSet());
        if (keys.isEmpty()) {
            notificationReadRepository.deleteByUser_Id(user.getId());
            return notifications;
        }
        notificationReadRepository.deleteByUser_IdAndNotificationKeyNotIn(user.getId(), keys);

        Set<String> read = readKeys(user);
        return notifications.stream().map(n -> n.markRead(read.contains(n.id()))).toList();
    }

    /** Marque une notification lue. Une clé déjà lue, ou devenue caduque, ne fait rien. */
    @Transactional
    public void markRead(String username, String notificationKey) {
        AppUser user = requireUser(username);
        if (readKeys(user).contains(notificationKey)) return;
        boolean exists = buildNotifications().stream().anyMatch(n -> n.id().equals(notificationKey));
        if (!exists) return;
        notificationReadRepository.save(new NotificationRead(user, notificationKey));
    }

    /** Marque lues toutes les notifications actuellement affichées. */
    @Transactional
    public void markAllRead(String username) {
        AppUser user = requireUser(username);
        Set<String> read = readKeys(user);
        buildNotifications().stream()
                .map(NotificationResponse::id)
                .filter(key -> !read.contains(key))
                .forEach(key -> notificationReadRepository.save(new NotificationRead(user, key)));
    }

    /**
     * Deux familles de notifications : les traitements dont le foulon est arrivé à son terme
     * et qui attendent leurs résultats, puis les alertes de stock chimique.
     * Les fiches à compléter passent en premier : ce sont elles qui bloquent la production.
     */
    private List<NotificationResponse> buildNotifications() {
        var notifications = new ArrayList<NotificationResponse>();
        LocalDateTime now = LocalDateTime.now(BusinessCalendar.ZONE);

        for (var treatment : treatmentRecordRepository.findAllByStatusOrderByExpectedEndAtAsc(TreatmentStatus.EN_COURS)) {
            boolean finished = !treatment.getExpectedEndAt().isAfter(now);
            notifications.add(new NotificationResponse(
                    // L'état fait partie de la clé : avoir lu « en cours » ne doit pas faire
                    // taire le « terminé » du même traitement, qui appelle une saisie.
                    "treatment-" + treatment.getId() + (finished ? "-termine" : "-en-cours"),
                    finished ? "Traitement terminé" : "Traitement en cours",
                    finished
                            ? treatment.getStage().label() + " du lot " + treatment.getLot().getId()
                                + " : le foulon est terminé, saisissez les résultats."
                            : treatment.getStage().label() + " du lot " + treatment.getLot().getId()
                                + " : fin prévue dans " + remaining(now, treatment.getExpectedEndAt()) + ".",
                    NotificationDestination.TREATMENT_SHEET,
                    treatment.getId().toString(),
                    treatment.getExpectedEndAt().atZone(BusinessCalendar.ZONE).toInstant(),
                    finished ? NotificationSeverity.WARNING : NotificationSeverity.INFO,
                    false));
        }

        chemicalProductRepository.findLowStock().forEach(chemical -> notifications.add(new NotificationResponse(
                "chemical-low-" + chemical.getId(),
                "Alerte de stock chimique",
                chemical.getName() + " : " + chemical.getStock() + " " + chemical.getUnit()
                        + " disponibles (seuil " + chemical.getMinStock() + ").",
                NotificationDestination.CHEMICALS,
                null,
                null,
                NotificationSeverity.WARNING,
                false)));

        return notifications;
    }

    private Set<String> readKeys(AppUser user) {
        return notificationReadRepository.findAllByUser_Id(user.getId()).stream()
                .map(NotificationRead::getNotificationKey)
                .collect(Collectors.toSet());
    }

    private AppUser requireUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Utilisateur introuvable : " + username));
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
