package com.aryan.skyroute.ancillary.dto;

import lombok.Builder;

@Builder
public record MealResponse(
        Long id,
        String code,
        String name,
        String mealType,
        String dietaryInfo,
        String ingredients,
        String imageUrl,
        boolean available,
        Integer advanceBookingHours,
        int displayOrder
) {
}
