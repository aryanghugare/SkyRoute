package com.aryan.skyroute.pricing.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record BaggagePolicyRequest(
        @NotNull(message = "Fare is required") Long fareId,
        @NotBlank(message = "Name is required") @Size(max = 100) String name,
        @Size(max = 500) String description,
        @NotNull(message = "Number of cabin bags is required") @Min(0) @Max(5) Integer cabinPieces,
        @Positive @DecimalMax("50") BigDecimal cabinWeightPerPiece,
        @NotNull(message = "Number of checked bags is required") @Min(0) @Max(5) Integer checkInPieces,
        @Positive @DecimalMax("50") BigDecimal checkInWeightPerPiece,
        boolean priorityBaggage
) {
}
