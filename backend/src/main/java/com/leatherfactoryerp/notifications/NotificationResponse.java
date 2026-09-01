package com.leatherfactoryerp.notifications;

import java.time.Instant;

public record NotificationResponse(String id, String title, String message, NotificationDestination destination, Instant occurredAt, NotificationSeverity severity) {
    public enum NotificationDestination { PRODUCTION, CHEMICALS }
    public enum NotificationSeverity { INFO, WARNING }
}
