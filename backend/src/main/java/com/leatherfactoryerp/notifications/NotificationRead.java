package com.leatherfactoryerp.notifications;

import com.leatherfactoryerp.auth.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Trace qu'un utilisateur a ouvert une notification.
 *
 * <p>Les notifications elles-mêmes ne sont pas stockées : elles se déduisent des
 * traitements en cours et des stocks bas. Seule la lecture se conserve, faute de quoi
 * la pastille rouge réapparaîtrait au moindre rechargement de page.
 */
@Entity
@Table(name = "notification_reads")
public class NotificationRead {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    /** Clé calculée par {@link NotificationService}, stable tant que la situation dure. */
    @Column(name = "notification_key", nullable = false, length = 120)
    private String notificationKey;

    @Column(name = "read_at", nullable = false, updatable = false)
    private Instant readAt;

    protected NotificationRead() {
    }

    public NotificationRead(AppUser user, String notificationKey) {
        this.id = UUID.randomUUID();
        this.user = user;
        this.notificationKey = notificationKey;
        this.readAt = Instant.now();
    }

    public String getNotificationKey() {
        return notificationKey;
    }

    public Instant getReadAt() {
        return readAt;
    }
}
