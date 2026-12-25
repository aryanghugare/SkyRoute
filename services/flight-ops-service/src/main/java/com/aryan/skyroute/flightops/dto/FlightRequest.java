package com.aryan.skyroute.flightops.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.Locale;

public record FlightRequest(
        @NotNull(message = "Flight number is required")
        @Pattern(regexp = "[A-Z0-9]{2}[0-9]{1,4}",
                message = "Flight number is the airline code and up to 4 digits, e.g. AI101") String flightNumber,
        @NotNull(message = "Aircraft is required") Long aircraftId,
        @NotNull(message = "Departure airport is required") Long departureAirportId,
        @NotNull(message = "Arrival airport is required") Long arrivalAirportId
) {

    public FlightRequest {
        flightNumber = flightNumber == null ? null : flightNumber.trim().toUpperCase(Locale.ROOT);
    }
}
