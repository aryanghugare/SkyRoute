package com.aryan.skyroute.seat.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/** Position and type of a seat come from the layout and cannot be edited. */
public record SeatUpdateRequest(
        @NotNull(message = "Say if the seat has extra legroom") Boolean extraLegroom,
        @NotNull(message = "Say if the seat is blocked") Boolean blocked,
        @NotNull(message = "Surcharge is required")
        @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal surcharge
) {
}
