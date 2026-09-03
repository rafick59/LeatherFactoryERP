package com.leatherfactoryerp.notifications;

import java.time.Instant;

/**
 * {@code targetId} porte la fiche de production à ouvrir lorsque la notification
 * invite à saisir des résultats ; il est nul pour les alertes de stock.
 *
 * <p>{@code read} vaut pour l'utilisateur qui interroge : la même notification est lue
 * pour l'un et non lue pour l'autre.
 */
public record NotificationResponse(
        String id,
        String title,
        String message,
        NotificationDestination destination,
        String targetId,
        Instant occurredAt,
        NotificationSeverity severity,
        boolean read
) {
    public enum NotificationDestination { PRODUCTION, CHEMICALS, TREATMENT_SHEET }
    public enum NotificationSeverity { INFO, WARNING }

    NotificationResponse markRead(boolean value) {
        return new NotificationResponse(id, title, message, destination, targetId, occurredAt, severity, value);
    }
}
