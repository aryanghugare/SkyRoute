package com.aryan.skyroute.common.dto;

import com.aryan.skyroute.common.enums.AirlineStatus;
import lombok.Builder;

import java.time.Instant;

/**
 * An airline, owned by airline-core-service.
 */
@Builder
public record AirlineResponse(
        Long id,
        String iataCode,
        String icaoCode,
        String name,
        String alias,
        String country,
        String logoUrl,
        String website,
        String alliance,
        AirlineStatus status,
        Long ownerId,
        Long headquartersCityId,
        String supportEmail,
        String supportPhone,
        String supportHours,
        Instant createdAt,
        Instant updatedAt
) {
}
