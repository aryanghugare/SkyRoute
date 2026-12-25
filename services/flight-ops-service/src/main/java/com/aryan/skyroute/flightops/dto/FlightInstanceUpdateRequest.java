package com.aryan.skyroute.flightops.dto;

import com.aryan.skyroute.common.enums.FlightStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** Send all fields: the current values for whatever does not change. */
public record FlightInstanceUpdateRequest(
        @NotNull(message = "Departure time is required") LocalDateTime departureTime,
        @NotNull(message = "Arrival time is required") LocalDateTime arrivalTime,
        @NotNull(message = "Status is required") FlightStatus status,
        @Size(max = 10) String terminal,
        @Size(max = 10) String gate
) {
}
