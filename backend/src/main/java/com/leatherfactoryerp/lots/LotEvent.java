package com.leatherfactoryerp.lots;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "lot_events")
public class LotEvent {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @jakarta.persistence.JoinColumn(name = "lot_id", nullable = false)
    private Lot lot;

    @Enumerated(EnumType.STRING) @Column(name = "event_type", nullable = false)
    private LotEventType eventType;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected LotEvent() {
    }

    public LotEvent(Lot lot, LotEventType eventType, String title, String description) {
        this.lot = lot;
        this.eventType = eventType;
        this.title = title;
        this.description = description;
        this.occurredAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Lot getLot() {
        return lot;
    }

    public LotEventType getEventType() {
        return eventType;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
