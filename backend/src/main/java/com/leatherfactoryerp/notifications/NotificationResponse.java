package com.leatherfactoryerp.notifications;

import java.time.Instant;

/**
 * {@code targetId} porte la fiche de production à ouvrir lorsque la notification
 * invite à saisir des résultats ; il est nul pour les alertes de stock.
 */
public record NotificationResponse(
        String id,
        String title,
        String message,
        NotificationDestination destination,
        String targetId,
        Instant occurredAt,
        NotificationSeverity severity
) {
    public enum NotificationDestination { PRODUCTION, CHEMICALS, TREATMENT_SHEET }
    public enum NotificationSeverity { INFO, WARNING }
}
