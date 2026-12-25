package com.aryan.skyroute.flightops.dto;

import com.aryan.skyroute.common.enums.CabinClassType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/** Query parameters of the search. Route, date, passengers and cabin are required, the rest filters. */
public record FlightSearchRequest(
        @NotNull(message = "Choose a departure airport") Long departureAirportId,
        @NotNull(message = "Choose an arrival airport") Long arrivalAirportId,
        @NotNull(message = "Choose a date") LocalDate date,
        @NotNull(message = "Number of passengers is required") @Min(1) @Max(9) Integer passengers,
        @NotNull(message = "Choose a cabin") CabinClassType cabinClass,
        Set<Long> airlineIds,
        String alliance,
        @PositiveOrZero BigDecimal minPrice,
        @PositiveOrZero BigDecimal maxPrice,
        TimeWindow departureWindow,
        TimeWindow arrivalWindow,
        @Positive Integer maxDurationMinutes,
        SortBy sortBy,
        Boolean descending,
        @Min(0) Integer page,
        @Min(1) @Max(50) Integer size
) {

    public enum SortBy { PRICE, DEPARTURE, ARRIVAL, DURATION }

    public FlightSearchRequest {
        sortBy = sortBy == null ? SortBy.DEPARTURE : sortBy;
        descending = descending != null && descending;
        page = page == null ? 0 : page;
        size = size == null ? 20 : size;
        airlineIds = airlineIds == null ? Set.of() : airlineIds;
    }

    public boolean hasPriceFilter() {
        return minPrice != null || maxPrice != null;
    }
}
