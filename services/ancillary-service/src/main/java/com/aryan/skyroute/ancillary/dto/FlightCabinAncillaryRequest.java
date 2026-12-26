package com.aryan.skyroute.ancillary.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/** maxQuantity is 1 and available is true if left out. The price of an included extra is always 0. */
public record FlightCabinAncillaryRequest(
        @NotNull(message = "Flight is required") Long flightId,
        @NotNull(message = "Cabin is required") Long cabinClassId,
        @NotNull(message = "Extra is required") Long ancillaryId,
        @NotNull(message = "Price is required") @PositiveOrZero @Digits(integer = 7, fraction = 2) BigDecimal price,
        @Min(1) @Max(20) Integer maxQuantity,
        boolean includedInFare,
        Boolean available
) {
    public FlightCabinAncillaryRequest {
        price = includedInFare ? BigDecimal.ZERO : price;
        maxQuantity = maxQuantity == null ? 1 : maxQuantity;
        available = available == null || available;
    }
}
