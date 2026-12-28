package com.aryan.skyroute.booking.dto;

import com.aryan.skyroute.booking.model.BookedFlight;
import com.aryan.skyroute.common.enums.BookingStatus;
import com.aryan.skyroute.common.enums.CabinClassType;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

/** For lists: one row per booking, without passengers. */
@Builder
public record BookingSummary(
        Long id,
        String reference,
        BookingStatus status,
        Long flightInstanceId,
        BookedFlight flight,
        CabinClassType cabinClass,
        String fareName,
        int passengerCount,
        BigDecimal totalAmount,
        String currency,
        String contactName,
        boolean refundDue,
        Instant createdAt,
        Instant expiresAt
) {
}
