package com.aryan.skyroute.common.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Builder;

import java.math.BigDecimal;

/**
 * booking-service asks payment-service to open a Razorpay order.
 */
@Builder
public record PaymentInitiateRequest(
        @NotNull Long bookingId,
        @NotNull Long userId,
        @NotNull @Positive BigDecimal amount,
        @NotBlank String currency,
        String description
) {
}
