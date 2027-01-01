package com.aryan.skyroute.booking.service;

import com.aryan.skyroute.booking.client.AirlineClient;
import com.aryan.skyroute.booking.client.PaymentClient;
import com.aryan.skyroute.booking.client.SeatClient;
import com.aryan.skyroute.booking.config.BookingSettings;
import com.aryan.skyroute.booking.dto.AuditResponse;
import com.aryan.skyroute.booking.dto.BookingRequest;
import com.aryan.skyroute.booking.dto.BookingResponse;
import com.aryan.skyroute.booking.dto.BookingSummary;
import com.aryan.skyroute.booking.model.AuditAction;
import com.aryan.skyroute.booking.model.Booking;
import com.aryan.skyroute.booking.model.Passenger;
import com.aryan.skyroute.booking.model.Ticket;
import com.aryan.skyroute.booking.repository.BookingRepository;
import com.aryan.skyroute.booking.repository.BookingSpecification;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.dto.PaymentInitiateRequest;
import com.aryan.skyroute.common.dto.PaymentInitiateResponse;
import com.aryan.skyroute.common.dto.SeatHoldRequest;
import com.aryan.skyroute.common.enums.BookingStatus;
import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.exception.ServiceUnavailableException;
import com.aryan.skyroute.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookings;
    private final BookingPlanner planner;
    private final AirlineClient airlines;
    private final PaymentClient payments;
    private final SeatClient seats;
    private final BookingSettings settings;
    private final TransactionTemplate transaction;
    private final AuditLog audit;
    private final ApplicationEventPublisher events;

    /**
     * Saves the booking as PENDING. Its seats are kept until it is paid or expires. The calls to other
     * services happen before the transaction, so no database connection waits for them.
     *
     * <p>The seats are first held in Redis. That turns away everyone else who wants the same seat within a
     * millisecond, before they reach the database. The database check stays: it is what decides.
     */
    public BookingResponse create(CurrentUser user, BookingRequest request) {
        Booking booking = planner.plan(request);
        booking.setUserId(user.id());
        booking.setExpiresAt(Instant.now().plus(settings.paymentWindow()));
        booking.setReference(newReference());
        List<Long> seatIds = seatIdsOf(booking);
        boolean held = holdSeats(booking, seatIds);
        try {
            return transaction.execute(tx -> {
                bookings.lockDeparture(booking.getFlightInstanceId());
                List<String> taken = bookings.findTakenSeats(seatIds, Instant.now());
                if (!taken.isEmpty()) {
                    throw new ConflictException("Someone else is booking seat " + String.join(", ", taken));
                }
                bookings.save(booking);
                audit.record(booking, AuditAction.CREATED, user, null);
                return BookingMapper.toResponse(booking);
            });
        } catch (RuntimeException e) {
            if (held) {
                // Nothing was saved, so the seats must not stay held for a booking that does not exist.
                releaseSeats(booking.getReference(), seatIds);
            }
            throw e;
        }
    }

    /**
     * Returns false if the holds cannot be reached. The booking then goes on: the database alone still
     * makes sure that a seat is sold once.
     */
    private boolean holdSeats(Booking booking, List<Long> seatIds) {
        boolean held;
        try {
            held = seats.hold(new SeatHoldRequest(booking.getReference(), booking.getFlightInstanceId(),
                    Set.copyOf(seatIds), settings.paymentWindow().toSeconds()));
        } catch (ServiceUnavailableException e) {
            held = false;
        }
        if (!held) {
            log.warn("Seats of booking {} are not held in Redis, the database decides alone",
                    booking.getReference());
        }
        return held;
    }

    /** Frees the seats at once. If that fails they are free when the time to pay is over. */
    private void releaseSeats(String reference, List<Long> seatIds) {
        try {
            seats.release(reference, seatIds);
        } catch (RuntimeException e) {
            log.warn("Seats of booking {} stay held until they expire: {}", reference, e.getMessage());
        }
    }

    private static List<Long> seatIdsOf(Booking booking) {
        return booking.getPassengers().stream().map(Passenger::getSeatInstanceId).toList();
    }

    /** What the app needs to open Razorpay checkout. Can be asked again until the booking expires. */
    public PaymentInitiateResponse startPayment(CurrentUser user, Long id) {
        Booking booking = bookings.findById(id).filter(b -> b.getUserId().equals(user.id()))
                .orElseThrow(() -> notFound(id));
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ConflictException("This booking is " + booking.getStatus() + " and cannot be paid");
        }
        if (!booking.getExpiresAt().isAfter(Instant.now())) {
            throw new ConflictException("The time to pay is over. Please book again.");
        }
        return payments.initiate(PaymentInitiateRequest.builder()
                .bookingId(booking.getId())
                .userId(user.id())
                .amount(booking.getTotalAmount())
                .currency(booking.getCurrency())
                .description("Booking " + booking.getReference())
                .build());
    }

    /** For the traveler who booked and for the airline. Anyone else sees "not found". */
    public BookingResponse get(CurrentUser user, Long id) {
        Booking booking = bookings.findWithPassengersById(id).orElseThrow(() -> notFound(id));
        if (!canSee(user, booking)) {
            throw notFound(id);
        }
        return BookingMapper.toResponse(booking);
    }

    /** status is optional. Newest first. */
    public PageResponse<BookingSummary> listOwn(CurrentUser user, BookingStatus status, int page, int size) {
        Specification<Booking> spec = (booking, query, cb) -> status == null
                ? cb.equal(booking.get("userId"), user.id())
                : cb.and(cb.equal(booking.get("userId"), user.id()), cb.equal(booking.get("status"), status));
        return list(spec, page, size);
    }

    /** search looks in the reference, the contact and the names of the passengers. */
    public PageResponse<BookingSummary> listOfAirline(CurrentUser user, String search, BookingStatus status,
                                                      Long flightInstanceId, int page, int size) {
        Long airlineId = airlines.getAirlineByOwner(user.id()).id();
        return list(BookingSpecification.ofAirline(airlineId, search, status, flightInstanceId), page, size);
    }

    /** Only before it is paid. */
    public BookingResponse cancel(CurrentUser user, Long id) {
        List<Long> seatIds = new ArrayList<>();
        BookingResponse cancelled = change(id, booking -> {
            if (!booking.getUserId().equals(user.id())) {
                throw notFound(id);
            }
            if (booking.getStatus() != BookingStatus.PENDING) {
                throw new ConflictException("This booking is " + booking.getStatus() + " and cannot be cancelled");
            }
            booking.setStatus(BookingStatus.CANCELLED);
            audit.record(booking, AuditAction.CANCELLED, user, null);
            seatIds.addAll(seatIdsOf(booking));
        });
        releaseSeats(cancelled.reference(), seatIds);
        return cancelled;
    }

    /**
     * The payment arrived: issues the tickets. If it came too late, the seats may have been sold to someone
     * else; the booking then stays as it is and is marked for a refund. Safe to call again.
     */
    public void paymentCompleted(Long id, String razorpayPaymentId) {
        change(id, booking -> {
            if (razorpayPaymentId.equals(booking.getRazorpayPaymentId())) {
                return;
            }
            if (booking.getRazorpayPaymentId() != null) {
                throw new ConflictException("Booking " + id + " was already paid with another payment");
            }
            // Also when paid in time: nobody may take the seats between this check and the commit.
            bookings.lockDeparture(booking.getFlightInstanceId());
            Instant now = Instant.now();
            booking.setRazorpayPaymentId(razorpayPaymentId);
            String problem = whyNotConfirmed(booking, now);
            if (problem != null) {
                booking.setRefundDue(true);
                audit.record(booking, AuditAction.REFUND_DUE, null, problem + "; payment " + razorpayPaymentId);
                log.warn("Booking {} needs a refund: {}", id, problem);
                return;
            }
            booking.setStatus(BookingStatus.CONFIRMED);
            booking.setConfirmedAt(now);
            for (Passenger passenger : booking.getPassengers()) {
                Ticket ticket = new Ticket();
                ticket.setTicketNumber(Codes.ticketNumber());
                ticket.setPassenger(passenger);
                ticket.setIssuedAt(now);
                passenger.setTicket(ticket);
            }
            audit.record(booking, AuditAction.CONFIRMED, null, "Payment " + razorpayPaymentId);
            events.publishEvent(BookingMapper.toConfirmedEvent(booking));
        });
    }

    /** Returns null if the booking can be confirmed. */
    private String whyNotConfirmed(Booking booking, Instant now) {
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return "Paid after the traveler cancelled";
        }
        if (!booking.getDepartureAt().isAfter(now)) {
            return "Paid after the departure";
        }
        if (booking.getStatus() == BookingStatus.PENDING && booking.getExpiresAt().isAfter(now)) {
            return null;
        }
        // Too late, or an earlier attempt failed: the seats were free for others in the meantime.
        List<String> taken = bookings.findTakenSeats(seatIdsOf(booking), now);
        return taken.isEmpty() ? null : "Paid too late, seat " + String.join(", ", taken) + " is taken";
    }

    /** Frees the seats at once. Ignored if the booking was paid or ended in the meantime. */
    public void paymentFailed(Long id, String reason) {
        List<Long> seatIds = new ArrayList<>();
        BookingResponse booking = change(id, pending -> {
            if (pending.getStatus() == BookingStatus.PENDING) {
                pending.setStatus(BookingStatus.FAILED);
                audit.record(pending, AuditAction.PAYMENT_FAILED, null, reason);
                seatIds.addAll(seatIdsOf(pending));
            }
        });
        if (!seatIds.isEmpty()) {
            releaseSeats(booking.reference(), seatIds);
        }
    }

    /** What happened to a booking, oldest first. Visible to whoever can see the booking. */
    public List<AuditResponse> history(CurrentUser user, Long id) {
        Booking booking = bookings.findById(id).filter(b -> canSee(user, b)).orElseThrow(() -> notFound(id));
        return audit.ofBooking(booking.getId());
    }

    /** action is optional. Newest first. */
    public PageResponse<AuditResponse> auditOfAirline(CurrentUser user, AuditAction action, int page, int size) {
        return audit.ofAirline(airlines.getAirlineByOwner(user.id()).id(), action, page, size);
    }

    /** Runs every minute: seats of bookings that were never paid become free again. */
    @Scheduled(fixedDelayString = "PT1M")
    public void expireUnpaid() {
        int expired = bookings.expireUnpaid(Instant.now());
        if (expired > 0) {
            log.info("{} unpaid bookings expired", expired);
        }
    }

    private BookingResponse change(Long id, Consumer<Booking> change) {
        try {
            return transaction.execute(tx -> {
                Booking booking = bookings.findWithPassengersById(id).orElseThrow(() -> notFound(id));
                change.accept(booking);
                bookings.flush();
                return BookingMapper.toResponse(booking);
            });
        } catch (OptimisticLockingFailureException e) {
            throw new ConflictException("This booking was changed at the same moment. Please look at it again.");
        }
    }

    private PageResponse<BookingSummary> list(Specification<Booking> spec, int page, int size) {
        Sort newestFirst = Sort.by(Sort.Direction.DESC, "createdAt", "id");
        return PageResponse.from(bookings.findAll(spec, PageRequest.of(page, size, newestFirst)),
                BookingMapper::toSummary);
    }

    private boolean canSee(CurrentUser user, Booking booking) {
        return booking.getUserId().equals(user.id()) || user.role() == UserRole.ROLE_AIRLINE_OWNER
                && airlines.getAirlineByOwner(user.id()).id().equals(booking.getAirlineId());
    }

    private String newReference() {
        String reference;
        do {
            reference = Codes.bookingReference();
        } while (bookings.existsByReference(reference));
        return reference;
    }

    private static ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Booking not found with id " + id);
    }
}
