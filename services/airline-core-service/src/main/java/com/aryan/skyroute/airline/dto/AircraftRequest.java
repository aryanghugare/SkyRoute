package com.aryan.skyroute.airline.dto;

import com.aryan.skyroute.common.enums.AircraftStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Locale;

/** Seats per cabin; leave out the cabins this aircraft does not have. */
public record AircraftRequest(
        @NotNull(message = "Registration code is required")
        @Pattern(regexp = "[A-Z0-9-]{2,10}", message = "Registration must be 2-10 letters, digits or dashes")
        String code,
        @NotBlank(message = "Model is required") @Size(max = 50) String model,
        @NotBlank(message = "Manufacturer is required") @Size(max = 50) String manufacturer,
        @PositiveOrZero @Max(900) Integer economySeats,
        @PositiveOrZero @Max(900) Integer premiumEconomySeats,
        @PositiveOrZero @Max(900) Integer businessSeats,
        @PositiveOrZero @Max(900) Integer firstClassSeats,
        @Positive Integer rangeKm,
        @Positive Integer cruisingSpeedKmh,
        @Min(1950) Integer yearOfManufacture,
        LocalDate nextMaintenanceDate,
        Long currentAirportId,
        AircraftStatus status
) {

    public AircraftRequest {
        code = code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }
}
