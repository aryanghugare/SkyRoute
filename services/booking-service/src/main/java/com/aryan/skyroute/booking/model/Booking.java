package com.aryan.skyroute.booking.model;

import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.enums.BookingStatus;
import com.aryan.skyroute.common.enums.CabinClassType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * One or more travelers on one departure. Flight, fare and prices are copies from the moment of
 * booking: what was sold does not change when the airline edits its fares later.
 */
@Entity
@Table(name = "bookings", indexes = {
        @Index(name = "idx_bookings_user", columnList = "user_id, created_at"),
        @Index(name = "idx_bookings_airline", columnList = "airline_id, created_at"),
        @Index(name = "idx_bookings_expiry", columnList = "status, expires_at")})
@Getter
@Setter
@NoArgsConstructor
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** What the traveler quotes, e.g. K7QX2M. */
    @Column(nullable = false, updatable = false, unique = true, length = 6)
    private String reference;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "airline_id", nullable = false, updatable = false)
    private Long airlineId;

    @Column(nullable = false, updatable = false)
    private Long flightInstanceId;

    @Column(nullable = false, updatable = false)
    private Instant departureAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private CabinClassType cabinClass;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private BookedFlight flight;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private FareResponse fare;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private List<BookedItem> items = List.of();

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<Passenger> passengers = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private int passengerCount;

    @Column(nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal fareTotal;

    @Column(nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal seatTotal;

    @Column(nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal addOnTotal;

    @Column(nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, updatable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 100)
    private String contactName;

    @Column(nullable = false, length = 150)
    private String contactEmail;

    @Column(nullable = false, length = 20)
    private String contactPhone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.PENDING;

    /** A PENDING booking that is not paid by then expires. */
    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(length = 50)
    private String razorpayPaymentId;

    private Instant confirmedAt;

    /** The money arrived but the booking could not be kept. */
    @Column(nullable = false)
    @ColumnDefault("false")
    private boolean refundDue;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Payment, expiry and cancellation can happen at the same moment: only one of them wins. */
    @Version
    private long version;

    public void addPassenger(Passenger passenger) {
        passenger.setBooking(this);
        passengers.add(passenger);
    }
}
