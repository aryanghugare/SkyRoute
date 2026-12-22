package com.aryan.skyroute.common.event;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * payment-service verified a payment; booking-service confirms the booking.
 */
@Builder
public record PaymentCompletedEvent(
        String eventId,
        Long paymentId,
        Long bookingId,
        Long userId,
        BigDecimal amount,
        String currency,
        String razorpayPaymentId,
        Instant paidAt
) {
    public static final String TOPIC = "payment.completed";
}
