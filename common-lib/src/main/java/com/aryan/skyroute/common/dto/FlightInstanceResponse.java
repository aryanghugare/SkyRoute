package com.aryan.skyroute.common.dto;

import com.aryan.skyroute.common.enums.FlightStatus;
import lombok.Builder;

import java.time.LocalDateTime;

/**
 * One departure of a flight on a date, owned by flight-ops-service.
 * Departure and arrival are local times at their airports, as printed on a ticket.
 */
@Builder(toBuilder = true)
public record FlightInstanceResponse(
        Long id,
        Long flightId,
        String flightNumber,
        AirlineResponse airline,
        AircraftResponse aircraft,
        AirportResponse departureAirport,
        AirportResponse arrivalAirport,
        LocalDateTime departureTime,
        LocalDateTime arrivalTime,
        Integer durationMinutes,
        Integer totalSeats,
        Integer availableSeats,
        String terminal,
        String gate,
        FlightStatus status,
        FareResponse lowestFare
) {
}
