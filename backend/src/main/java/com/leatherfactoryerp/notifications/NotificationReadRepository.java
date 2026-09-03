package com.leatherfactoryerp.notifications;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationReadRepository extends JpaRepository<NotificationRead, UUID> {

    List<NotificationRead> findAllByUser_Id(UUID userId);

    /**
     * Purge les lectures dont la notification n'existe plus — traitement clôturé, stock
     * réapprovisionné. Sans cela la table grossirait indéfiniment.
     */
    void deleteByUser_IdAndNotificationKeyNotIn(UUID userId, Collection<String> keys);

    void deleteByUser_Id(UUID userId);
}
