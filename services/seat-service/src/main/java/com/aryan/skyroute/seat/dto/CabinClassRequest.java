package com.aryan.skyroute.seat.dto;

import com.aryan.skyroute.common.enums.CabinClassType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CabinClassRequest(
        @NotNull(message = "Aircraft is required") Long aircraftId,
        @NotNull(message = "Cabin type is required") CabinClassType type,
        @Size(max = 255) String description,
        @Positive @Max(100) Integer seatPitchInches,
        @Positive @Max(50) Integer seatWidthInches
) {
}
