package com.aryan.skyroute.ancillary.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

/** available is true if left out. */
public record MealRequest(
        @NotNull(message = "Code is required")
        @Pattern(regexp = "[A-Z0-9]{2,10}", message = "Code is 2 to 10 letters or digits, e.g. VGML") String code,
        @NotBlank(message = "Name is required") @Size(max = 100) String name,
        @NotBlank(message = "Meal type is required") @Size(max = 50) String mealType,
        @Size(max = 200) String dietaryInfo,
        @Size(max = 2000) String ingredients,
        @Size(max = 500) @Pattern(regexp = "https?://.+", message = "Image must be a web address") String imageUrl,
        Boolean available,
        @Min(1) @Max(168) Integer advanceBookingHours,
        int displayOrder
) {
    public MealRequest {
        code = code == null ? null : code.trim().toUpperCase(Locale.ROOT);
        available = available == null || available;
    }
}
