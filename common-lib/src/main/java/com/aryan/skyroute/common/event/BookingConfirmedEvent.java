package com.aryan.skyroute.common.event;

import com.aryan.skyroute.common.dto.BaggagePolicyResponse;
import com.aryan.skyroute.common.dto.FareBenefits;
import com.aryan.skyroute.common.enums.CabinClassType;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

/**
 * booking-service confirmed a paid booking. seat-service marks the seats as booked and
 * notification-service sends the email. Carries everything they need, so neither calls back.
 */
@Builder
public record BookingConfirmedEvent(
        String eventId,
        Long bookingId,
        String bookingReference,
        Long userId,
        String contactName,
        String contactEmail,
        String contactPhone,
        List<BookedPassenger> passengers,
        List<Long> seatInstanceIds,
        Long flightInstanceId,
        String flightNumber,
        String airlineName,
        String airlineLogoUrl,
        String aircraftModel,
        CabinClassType cabinClass,
        String departureAirportCode,
        String departureCity,
        String departureTerminal,
        String departureGate,
        LocalDateTime departureTime,
        String arrivalAirportCode,
        String arrivalCity,
        LocalDateTime arrivalTime,
        Integer durationMinutes,
        String fareName,
        BigDecimal fareTotal,
        BigDecimal seatTotal,
        BigDecimal addOnTotal,
        BigDecimal totalAmount,
        String currency,
        String razorpayPaymentId,
        FareBenefits benefits,
        BaggagePolicyResponse baggagePolicy,
        Instant confirmedAt
) {
    public static final String TOPIC = "booking.confirmed";
}
