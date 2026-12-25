package com.aryan.skyroute.flightops.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** A single departure outside any schedule. Times are local to each airport. */
public record FlightInstanceRequest(
        @NotNull(message = "Flight is required") Long flightId,
        @NotNull(message = "Departure time is required") LocalDateTime departureTime,
        @NotNull(message = "Arrival time is required") LocalDateTime arrivalTime,
        @Size(max = 10) String terminal,
        @Size(max = 10) String gate
) {
}
