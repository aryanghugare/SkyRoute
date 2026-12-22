package com.aryan.skyroute.common.event;

import lombok.Builder;

import java.time.Instant;

/**
 * flight-ops-service scheduled a departure; seat-service creates its seats.
 * eventId is unique per event so consumers can skip duplicates (Kafka delivers at least once).
 */
@Builder
public record FlightInstanceCreatedEvent(
        String eventId,
        Long flightInstanceId,
        Long flightId,
        Long aircraftId,
        Instant occurredAt
) {
    public static final String TOPIC = "flight-instance-created";
}
