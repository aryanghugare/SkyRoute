package com.aryan.skyroute.ancillary.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/** A price of 0 means the meal is free. available is true if left out. */
public record FlightMealRequest(
        @NotNull(message = "Flight is required") Long flightId,
        @NotNull(message = "Meal is required") Long mealId,
        @NotNull(message = "Price is required") @PositiveOrZero @Digits(integer = 7, fraction = 2) BigDecimal price,
        Boolean available
) {
    public FlightMealRequest {
        available = available == null || available;
    }
}
