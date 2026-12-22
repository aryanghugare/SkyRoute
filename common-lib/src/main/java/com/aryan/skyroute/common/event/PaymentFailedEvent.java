package com.aryan.skyroute.common.event;

import lombok.Builder;

import java.time.Instant;

/**
 * A payment failed; booking-service fails the booking so its seats are released.
 */
@Builder
public record PaymentFailedEvent(
        String eventId,
        Long paymentId,
        Long bookingId,
        Long userId,
        String reason,
        Instant failedAt
) {
    public static final String TOPIC = "payment.failed";
}
