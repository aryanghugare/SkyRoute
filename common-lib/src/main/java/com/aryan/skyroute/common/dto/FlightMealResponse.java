package com.aryan.skyroute.common.dto;

import lombok.Builder;

import java.math.BigDecimal;

/** A meal offered on one flight, owned by ancillary-service. Its id is what a booking refers to. */
@Builder
public record FlightMealResponse(
        Long id,
        Long flightId,
        Long mealId,
        String code,
        String name,
        String mealType,
        String dietaryInfo,
        String ingredients,
        String imageUrl,
        boolean requiresAdvanceBooking,
        Integer advanceBookingHours,
        BigDecimal price,
        boolean available
) {
}
