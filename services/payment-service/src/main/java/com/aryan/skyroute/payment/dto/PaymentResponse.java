package com.aryan.skyroute.payment.dto;

import com.aryan.skyroute.common.enums.PaymentStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

@Builder
public record PaymentResponse(
        Long id,
        Long bookingId,
        BigDecimal amount,
        String currency,
        String description,
        PaymentStatus status,
        String razorpayOrderId,
        String razorpayPaymentId,
        String failureReason,
        Instant createdAt,
        Instant paidAt
) {
}
