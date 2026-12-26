package com.aryan.skyroute.pricing.dto;

import com.aryan.skyroute.common.dto.FareBenefits;
import com.aryan.skyroute.common.enums.FareType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** taxesAndFees and airlineFees are 0 if left out; without benefits the fare includes only the seat. */
public record FareRequest(
        @NotBlank(message = "Name is required") @Size(max = 50) String name,
        @NotNull(message = "Fare type is required") FareType type,
        @NotNull(message = "Flight is required") Long flightId,
        @NotNull(message = "Cabin is required") Long cabinClassId,
        @NotNull(message = "Base fare is required") @Positive @Digits(integer = 7, fraction = 2) BigDecimal baseFare,
        @PositiveOrZero @Digits(integer = 7, fraction = 2) BigDecimal taxesAndFees,
        @PositiveOrZero @Digits(integer = 7, fraction = 2) BigDecimal airlineFees,
        FareBenefits benefits
) {
    public FareRequest {
        name = name == null ? null : name.trim();
        taxesAndFees = taxesAndFees == null ? BigDecimal.ZERO : taxesAndFees;
        airlineFees = airlineFees == null ? BigDecimal.ZERO : airlineFees;
        benefits = benefits == null ? FareBenefits.builder().build() : benefits;
    }
}
