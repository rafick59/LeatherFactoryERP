package com.leatherfactoryerp.dashboard;

import com.leatherfactoryerp.lots.HideKind;
import com.leatherfactoryerp.lots.LotEvent;
import java.time.Instant;

public record RecentEventResponse(String id, String lotId, HideKind hideKind, String title, String description, Instant occurredAt) {
    public static RecentEventResponse from(LotEvent event) {
        return new RecentEventResponse(event.getId().toString(), event.getLot().getId(), event.getLot().getHideKind(), event.getTitle(), event.getDescription(), event.getOccurredAt());
    }
}
