package com.aryan.skyroute.booking.service;

import com.aryan.skyroute.booking.client.AirlineClient;
import com.aryan.skyroute.booking.client.PaymentClient;
import com.aryan.skyroute.booking.config.BookingSettings;
import com.aryan.skyroute.booking.dto.BookingRequest;
import com.aryan.skyroute.booking.dto.BookingResponse;
import com.aryan.skyroute.booking.dto.BookingSummary;
import com.aryan.skyroute.booking.model.Booking;
import com.aryan.skyroute.booking.model.Passenger;
import com.aryan.skyroute.booking.model.Ticket;
import com.aryan.skyroute.booking.repository.BookingRepository;
import com.aryan.skyroute.booking.repository.BookingSpecification;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.dto.PaymentInitiateRequest;
import com.aryan.skyroute.common.dto.PaymentInitiateResponse;
import com.aryan.skyroute.common.enums.BookingStatus;
import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookings;
    private final BookingPlanner planner;
    private final AirlineClient airlines;
    private final PaymentClient payments;
    private final BookingSettings settings;
    private final TransactionTemplate transaction;

    /**
     * Saves the booking as PENDING. Its seats are kept until it is paid or expires. The calls to other
     * services happen before the transaction, so no database connection waits for them.
     */
    public BookingResponse create(CurrentUser user, BookingRequest request) {
        Booking booking = planner.plan(request);
        booking.setUserId(user.id());
        booking.setExpiresAt(Instant.now().plus(settings.paymentWindow()));
        List<Long> seatIds = booking.getPassengers().stream().map(Passenger::getSeatInstanceId).toList();
        return transaction.execute(tx -> {
            bookings.lockDeparture(booking.getFlightInstanceId());
            List<String> taken = bookings.findTakenSeats(seatIds, Instant.now());
            if (!taken.isEmpty()) {
                throw new ConflictException("Someone else is booking seat " + String.join(", ", taken));
            }
            booking.setReference(newReference());
            return BookingMapper.toResponse(bookings.save(booking));
        });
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
        return change(id, booking -> {
            if (!booking.getUserId().equals(user.id())) {
                throw notFound(id);
            }
            if (booking.getStatus() != BookingStatus.PENDING) {
                throw new ConflictException("This booking is " + booking.getStatus() + " and cannot be cancelled");
            }
            booking.setStatus(BookingStatus.CANCELLED);
        });
    }

    /** The payment arrived: issues the tickets. Safe to call again for the same payment. */
    public BookingResponse confirm(Long id, String razorpayPaymentId) {
        return change(id, booking -> {
            if (booking.getStatus() == BookingStatus.CONFIRMED
                    && razorpayPaymentId.equals(booking.getRazorpayPaymentId())) {
                return;
            }
            if (booking.getStatus() != BookingStatus.PENDING) {
                throw new ConflictException("This booking is " + booking.getStatus() + " and cannot be confirmed");
            }
            Instant now = Instant.now();
            booking.setStatus(BookingStatus.CONFIRMED);
            booking.setRazorpayPaymentId(razorpayPaymentId);
            booking.setConfirmedAt(now);
            for (Passenger passenger : booking.getPassengers()) {
                Ticket ticket = new Ticket();
                ticket.setTicketNumber(Codes.ticketNumber());
                ticket.setPassenger(passenger);
                ticket.setIssuedAt(now);
                passenger.setTicket(ticket);
            }
        });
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
