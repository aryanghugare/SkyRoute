package com.aryan.skyroute.booking.dto;

import com.aryan.skyroute.booking.model.BookedFlight;
import com.aryan.skyroute.booking.model.BookedItem;
import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.enums.BookingStatus;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.Gender;
import com.aryan.skyroute.common.enums.TicketStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** A whole booking. fare includes its rules, benefits and baggage as they were when booked. */
@Builder
public record BookingResponse(
        Long id,
        String reference,
        BookingStatus status,
        Long flightInstanceId,
        BookedFlight flight,
        CabinClassType cabinClass,
        FareResponse fare,
        List<PassengerResponse> passengers,
        List<BookedItem> items,
        BigDecimal fareTotal,
        BigDecimal seatTotal,
        BigDecimal addOnTotal,
        BigDecimal totalAmount,
        String currency,
        String contactName,
        String contactEmail,
        String contactPhone,
        String razorpayPaymentId,
        boolean refundDue,
        Instant createdAt,
        Instant expiresAt,
        Instant confirmedAt
) {
    /** passport shows only the last characters. */
    @Builder
    public record PassengerResponse(
            Long id,
            String firstName,
            String lastName,
            LocalDate dateOfBirth,
            Gender gender,
            String nationality,
            String passport,
            boolean wheelchair,
            String seatNumber,
            String ticketNumber,
            TicketStatus ticketStatus
    ) {
    }
}
