package com.aryan.skyroute.booking.model;

import lombok.Builder;

import java.time.LocalDateTime;

/** The departure as it was when booked, so the booking can be shown without asking other services. */
@Builder
public record BookedFlight(
        String flightNumber,
        String airlineName,
        String airlineLogoUrl,
        String aircraftModel,
        String departureAirportCode,
        String departureCity,
        String departureTerminal,
        String departureGate,
        LocalDateTime departureTime,
        String arrivalAirportCode,
        String arrivalCity,
        LocalDateTime arrivalTime,
        Integer durationMinutes
) {
}
