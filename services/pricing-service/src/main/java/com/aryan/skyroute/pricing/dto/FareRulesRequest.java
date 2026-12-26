package com.aryan.skyroute.pricing.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Fees are 0 if left out. A deadline that is left out means "until departure". */
public record FareRulesRequest(
        @NotNull(message = "Fare is required") Long fareId,
        @NotBlank(message = "Name is required") @Size(max = 100) String ruleName,
        @NotNull(message = "Say whether the fare is refundable") Boolean refundable,
        @NotNull(message = "Say whether the fare can be changed") Boolean changeable,
        @PositiveOrZero @Digits(integer = 7, fraction = 2) BigDecimal changeFee,
        @PositiveOrZero @Digits(integer = 7, fraction = 2) BigDecimal cancellationFee,
        @Min(0) @Max(365) Integer refundDeadlineDays,
        @Min(0) @Max(720) Integer changeDeadlineHours
) {
    public FareRulesRequest {
        changeFee = changeFee == null ? BigDecimal.ZERO : changeFee;
        cancellationFee = cancellationFee == null ? BigDecimal.ZERO : cancellationFee;
    }
}
