package com.aryan.skyroute.booking.dto;

import com.aryan.skyroute.booking.model.BookedFlight;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.TicketStatus;
import lombok.Builder;

import java.time.Instant;

@Builder
public record TicketResponse(
        String ticketNumber,
        TicketStatus status,
        Instant issuedAt,
        String passengerName,
        String seatNumber,
        String bookingReference,
        BookedFlight flight,
        CabinClassType cabinClass
) {
}
