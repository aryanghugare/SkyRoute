package com.aryan.skyroute.booking.service;

import com.aryan.skyroute.booking.client.AirlineClient;
import com.aryan.skyroute.booking.dto.TicketResponse;
import com.aryan.skyroute.booking.model.AuditAction;
import com.aryan.skyroute.booking.model.Booking;
import com.aryan.skyroute.booking.model.Ticket;
import com.aryan.skyroute.booking.repository.TicketRepository;
import com.aryan.skyroute.common.enums.TicketStatus;
import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository tickets;
    private final AirlineClient airlines;
    private final TransactionTemplate transaction;
    private final AuditLog audit;

    /** For the traveler who booked and for the airline. */
    public TicketResponse get(CurrentUser user, String ticketNumber) {
        Ticket ticket = tickets.findByTicketNumber(ticketNumber).orElseThrow(() -> notFound(ticketNumber));
        Booking booking = ticket.getPassenger().getBooking();
        if (!booking.getUserId().equals(user.id()) && !isAirlineOf(user, booking)) {
            throw notFound(ticketNumber);
        }
        return BookingMapper.toResponse(ticket);
    }

    /** At the gate: a ticket can be used once. */
    public TicketResponse use(CurrentUser user, String ticketNumber) {
        Ticket ticket = tickets.findByTicketNumber(ticketNumber)
                .filter(t -> isAirlineOf(user, t.getPassenger().getBooking()))
                .orElseThrow(() -> notFound(ticketNumber));
        if (ticket.getStatus() != TicketStatus.ISSUED) {
            throw new ConflictException("This ticket is " + ticket.getStatus());
        }
        ticket.setStatus(TicketStatus.USED);
        try {
            transaction.executeWithoutResult(tx -> {
                tickets.save(ticket);
                audit.record(ticket.getPassenger().getBooking(), AuditAction.TICKET_USED, user,
                        "Ticket " + ticketNumber);
            });
        } catch (OptimisticLockingFailureException e) {
            throw new ConflictException("This ticket was used a moment ago");
        }
        return BookingMapper.toResponse(ticket);
    }

    private boolean isAirlineOf(CurrentUser user, Booking booking) {
        return user.role() == UserRole.ROLE_AIRLINE_OWNER
                && airlines.getAirlineByOwner(user.id()).id().equals(booking.getAirlineId());
    }

    private static ResourceNotFoundException notFound(String ticketNumber) {
        return new ResourceNotFoundException("Ticket not found with number " + ticketNumber);
    }
}
