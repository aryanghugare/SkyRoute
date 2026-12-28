package com.aryan.skyroute.booking.repository;

import com.aryan.skyroute.booking.model.Booking;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    /** With passengers and tickets, for a full response. */
    @EntityGraph(attributePaths = {"passengers", "passengers.ticket"})
    Optional<Booking> findWithPassengersById(Long id);

    boolean existsByReference(String reference);

    /** Seat numbers that a confirmed booking, or one that can still be paid, already has. */
    @Query("""
            SELECT p.seatNumber FROM Passenger p JOIN p.booking b
            WHERE p.seatInstanceId IN :seatInstanceIds
              AND (b.status = com.aryan.skyroute.common.enums.BookingStatus.CONFIRMED
                   OR b.status = com.aryan.skyroute.common.enums.BookingStatus.PENDING AND b.expiresAt > :now)
            ORDER BY p.seatNumber
            """)
    List<String> findTakenSeats(Collection<Long> seatInstanceIds, Instant now);

    /**
     * Until the transaction ends, no other transaction can book on this departure. Without it, two
     * requests at the same moment could both see a free seat and both book it.
     */
    @Query(value = "SELECT CAST(pg_advisory_xact_lock(:flightInstanceId) AS text)", nativeQuery = true)
    String lockDeparture(Long flightInstanceId);

    /** One statement for both, so every expired booking also gets its audit entry. */
    @Modifying
    @Transactional
    @Query(value = """
            WITH expired AS (
                UPDATE bookings SET status = 'EXPIRED', version = version + 1
                WHERE status = 'PENDING' AND expires_at <= :now
                RETURNING id, airline_id, reference)
            INSERT INTO booking_audit (booking_id, airline_id, reference, action, detail, created_at)
            SELECT id, airline_id, reference, 'EXPIRED', 'Not paid in time', :now FROM expired
            """, nativeQuery = true)
    int expireUnpaid(Instant now);

    /** Sold bookings per day, in the given time zone. Days without a booking are left out. */
    @Query(value = """
            SELECT CAST(confirmed_at AT TIME ZONE :zone AS date) AS day,
                   COUNT(*) AS bookings, SUM(passenger_count) AS passengers, SUM(total_amount) AS revenue
            FROM bookings
            WHERE airline_id = :airlineId AND status IN ('CONFIRMED', 'COMPLETED') AND confirmed_at >= :since
            GROUP BY 1
            """, nativeQuery = true)
    List<DailySales> findDailySales(Long airlineId, Instant since, String zone);

    interface DailySales {

        LocalDate getDay();

        long getBookings();

        long getPassengers();

        BigDecimal getRevenue();
    }
}
