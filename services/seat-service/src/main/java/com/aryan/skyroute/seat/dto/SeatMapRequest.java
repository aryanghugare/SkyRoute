package com.aryan.skyroute.seat.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Describes a cabin; the single seats are generated from it. Surcharges are optional and add up,
 * e.g. a window seat in an extra legroom row costs both.
 */
public record SeatMapRequest(
        @NotNull(message = "Cabin class is required") Long cabinClassId,
        @NotBlank(message = "Name is required") @Size(max = 100) String name,
        @NotNull(message = "Layout is required")
        @Pattern(regexp = "[1-5](-[1-5]){1,2}", message = "Write the seats between the aisles, e.g. 3-3 or 3-4-3")
        String layout,
        @NotNull @Min(1) @Max(99) Integer firstRow,
        @NotNull @Min(1) @Max(99) Integer totalRows,
        Set<Integer> extraLegroomRows,
        @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal windowSurcharge,
        @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal aisleSurcharge,
        @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal extraLegroomSurcharge
) {

    public SeatMapRequest {
        extraLegroomRows = extraLegroomRows == null ? Set.of() : extraLegroomRows;
        windowSurcharge = orZero(windowSurcharge);
        aisleSurcharge = orZero(aisleSurcharge);
        extraLegroomSurcharge = orZero(extraLegroomSurcharge);
    }

    private static BigDecimal orZero(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }
}
