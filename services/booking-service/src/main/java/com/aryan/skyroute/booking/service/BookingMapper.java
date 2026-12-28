package com.aryan.skyroute.booking.service;

import com.aryan.skyroute.booking.dto.BookingResponse;
import com.aryan.skyroute.booking.dto.BookingSummary;
import com.aryan.skyroute.booking.dto.TicketResponse;
import com.aryan.skyroute.booking.model.BookedFlight;
import com.aryan.skyroute.booking.model.Booking;
import com.aryan.skyroute.booking.model.Passenger;
import com.aryan.skyroute.booking.model.Ticket;
import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.event.BookedPassenger;
import com.aryan.skyroute.common.event.BookingConfirmedEvent;

import java.util.UUID;

final class BookingMapper {

    private static final int VISIBLE_PASSPORT_CHARACTERS = 3;

    private BookingMapper() {
    }

    static BookingSummary toSummary(Booking b) {
        return BookingSummary.builder()
                .id(b.getId())
                .reference(b.getReference())
                .status(b.getStatus())
                .flightInstanceId(b.getFlightInstanceId())
                .flight(b.getFlight())
                .cabinClass(b.getCabinClass())
                .fareName(b.getFare().name())
                .passengerCount(b.getPassengerCount())
                .totalAmount(b.getTotalAmount())
                .currency(b.getCurrency())
                .contactName(b.getContactName())
                .refundDue(b.isRefundDue())
                .createdAt(b.getCreatedAt())
                .expiresAt(b.getExpiresAt())
                .build();
    }

    static BookingResponse toResponse(Booking b) {
        return BookingResponse.builder()
                .id(b.getId())
                .reference(b.getReference())
                .status(b.getStatus())
                .flightInstanceId(b.getFlightInstanceId())
                .flight(b.getFlight())
                .cabinClass(b.getCabinClass())
                .fare(b.getFare())
                .passengers(b.getPassengers().stream().map(BookingMapper::toResponse).toList())
                .items(b.getItems())
                .fareTotal(b.getFareTotal())
                .seatTotal(b.getSeatTotal())
                .addOnTotal(b.getAddOnTotal())
                .totalAmount(b.getTotalAmount())
                .currency(b.getCurrency())
                .contactName(b.getContactName())
                .contactEmail(b.getContactEmail())
                .contactPhone(b.getContactPhone())
                .razorpayPaymentId(b.getRazorpayPaymentId())
                .refundDue(b.isRefundDue())
                .createdAt(b.getCreatedAt())
                .expiresAt(b.getExpiresAt())
                .confirmedAt(b.getConfirmedAt())
                .build();
    }

    private static BookingResponse.PassengerResponse toResponse(Passenger p) {
        Ticket ticket = p.getTicket();
        return BookingResponse.PassengerResponse.builder()
                .id(p.getId())
                .firstName(p.getFirstName())
                .lastName(p.getLastName())
                .dateOfBirth(p.getDateOfBirth())
                .gender(p.getGender())
                .nationality(p.getNationality())
                .passport(mask(p.getPassportNumber()))
                .wheelchair(p.isWheelchair())
                .seatNumber(p.getSeatNumber())
                .ticketNumber(ticket == null ? null : ticket.getTicketNumber())
                .ticketStatus(ticket == null ? null : ticket.getStatus())
                .build();
    }

    static TicketResponse toResponse(Ticket t) {
        Passenger passenger = t.getPassenger();
        Booking booking = passenger.getBooking();
        return TicketResponse.builder()
                .ticketNumber(t.getTicketNumber())
                .status(t.getStatus())
                .issuedAt(t.getIssuedAt())
                .passengerName(passenger.getFullName())
                .seatNumber(passenger.getSeatNumber())
                .bookingReference(booking.getReference())
                .flight(booking.getFlight())
                .cabinClass(booking.getCabinClass())
                .build();
    }

    static BookingConfirmedEvent toConfirmedEvent(Booking b) {
        BookedFlight flight = b.getFlight();
        FareResponse fare = b.getFare();
        return BookingConfirmedEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .bookingId(b.getId())
                .bookingReference(b.getReference())
                .userId(b.getUserId())
                .contactName(b.getContactName())
                .contactEmail(b.getContactEmail())
                .contactPhone(b.getContactPhone())
                .passengers(b.getPassengers().stream().map(p -> BookedPassenger.builder()
                        .fullName(p.getFullName())
                        .adult(p.isAdultOn(flight.departureTime().toLocalDate()))
                        .ticketNumber(p.getTicket().getTicketNumber())
                        .seatNumber(p.getSeatNumber())
                        .build()).toList())
                .seatInstanceIds(b.getPassengers().stream().map(Passenger::getSeatInstanceId).toList())
                .flightInstanceId(b.getFlightInstanceId())
                .flightNumber(flight.flightNumber())
                .airlineName(flight.airlineName())
                .airlineLogoUrl(flight.airlineLogoUrl())
                .aircraftModel(flight.aircraftModel())
                .cabinClass(b.getCabinClass())
                .departureAirportCode(flight.departureAirportCode())
                .departureCity(flight.departureCity())
                .departureTerminal(flight.departureTerminal())
                .departureGate(flight.departureGate())
                .departureTime(flight.departureTime())
                .arrivalAirportCode(flight.arrivalAirportCode())
                .arrivalCity(flight.arrivalCity())
                .arrivalTime(flight.arrivalTime())
                .durationMinutes(flight.durationMinutes())
                .fareName(fare.name())
                .fareTotal(b.getFareTotal())
                .seatTotal(b.getSeatTotal())
                .addOnTotal(b.getAddOnTotal())
                .totalAmount(b.getTotalAmount())
                .currency(b.getCurrency())
                .razorpayPaymentId(b.getRazorpayPaymentId())
                .benefits(fare.benefits())
                .baggagePolicy(fare.baggagePolicy())
                .confirmedAt(b.getConfirmedAt())
                .build();
    }

    static String mask(String passport) {
        if (passport == null) {
            return null;
        }
        int hidden = passport.length() - VISIBLE_PASSPORT_CHARACTERS;
        return "*".repeat(hidden) + passport.substring(hidden);
    }
}
