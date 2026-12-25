package com.aryan.skyroute.common.dto;

import lombok.Builder;

/** A flight number on a route, owned by flight-ops-service. Its departures are FlightInstanceResponse. */
@Builder
public record FlightResponse(
        Long id,
        String flightNumber,
        Long airlineId,
        Long aircraftId,
        AirportResponse departureAirport,
        AirportResponse arrivalAirport,
        boolean active
) {
}
