package com.aryan.skyroute.common.event;

import lombok.Builder;

/**
 * A traveler on a confirmed booking. Passport and medical data are left out on purpose:
 * no consumer needs them, and events stay stored in Kafka.
 */
@Builder
public record BookedPassenger(
        String fullName,
        boolean adult,
        String ticketNumber,
        String seatNumber
) {
}
