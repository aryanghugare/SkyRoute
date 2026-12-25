package com.aryan.skyroute.airline.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

/** Status and owner are not here: the owner is the caller, the status is changed by admins only. */
public record AirlineRequest(
        @NotNull(message = "IATA code is required")
        @Pattern(regexp = "[A-Z0-9]{2}", message = "IATA code must be 2 letters or digits") String iataCode,
        @NotNull(message = "ICAO code is required")
        @Pattern(regexp = "[A-Z]{3}", message = "ICAO code must be 3 letters") String icaoCode,
        @NotBlank(message = "Airline name is required") @Size(max = 100) String name,
        @Size(max = 100) String alias,
        @NotBlank(message = "Country is required") @Size(max = 100) String country,
        @Pattern(regexp = "https?://\\S+", message = "Enter a link starting with http:// or https://")
        @Size(max = 255) String logoUrl,
        @Pattern(regexp = "https?://\\S+", message = "Enter a link starting with http:// or https://")
        @Size(max = 255) String website,
        @Size(max = 50) String alliance,
        Long headquartersCityId,
        @Email(message = "Enter a valid email") @Size(max = 255) String supportEmail,
        @Size(max = 20) String supportPhone,
        @Size(max = 100) String supportHours
) {

    public AirlineRequest {
        iataCode = iataCode == null ? null : iataCode.trim().toUpperCase(Locale.ROOT);
        icaoCode = icaoCode == null ? null : icaoCode.trim().toUpperCase(Locale.ROOT);
    }
}
