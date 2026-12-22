package com.aryan.skyroute.location.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** timeZone is an IANA id such as Asia/Kolkata. */
public record AirportRequest(
        @NotNull(message = "IATA code is required")
        @Pattern(regexp = "[A-Za-z]{3}", message = "IATA code must be 3 letters") String iataCode,
        @NotBlank(message = "Airport name is required") @Size(max = 255) String name,
        @NotBlank(message = "Time zone is required") String timeZone,
        @NotNull(message = "City is required") Long cityId,
        @Size(max = 255) String street,
        @Size(max = 20) String postalCode,
        @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @DecimalMin("-180") @DecimalMax("180") Double longitude
) {

    public AirportRequest {
        iataCode = CityRequest.upper(iataCode);
    }
}
