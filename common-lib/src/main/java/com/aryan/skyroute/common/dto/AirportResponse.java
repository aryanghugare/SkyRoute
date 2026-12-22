package com.aryan.skyroute.common.dto;

import lombok.Builder;

/**
 * An airport, owned by location-service. timeZone is an IANA id, e.g. Asia/Kolkata.
 */
@Builder
public record AirportResponse(
        Long id,
        String iataCode,
        String name,
        String timeZone,
        CityResponse city,
        String street,
        String postalCode,
        Double latitude,
        Double longitude
) {
}
