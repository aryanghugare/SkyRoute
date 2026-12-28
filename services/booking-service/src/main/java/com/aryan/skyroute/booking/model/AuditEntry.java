package com.aryan.skyroute.booking.model;

import com.aryan.skyroute.common.enums.UserRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

/**
 * One thing that happened to a booking: what, when and by whom. Only ever added, never changed or
 * deleted, and saved together with the change itself: there is no change without its entry.
 */
@Entity
@Immutable
@Table(name = "booking_audit", indexes = {
        @Index(name = "idx_booking_audit_booking", columnList = "booking_id"),
        @Index(name = "idx_booking_audit_airline", columnList = "airline_id, created_at")})
@Getter
@Setter
@NoArgsConstructor
public class AuditEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    @Column(name = "airline_id", nullable = false)
    private Long airlineId;

    @Column(nullable = false, length = 6)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AuditAction action;

    /** Empty when SkyRoute did it by itself, e.g. after a payment or when the time to pay was over. */
    private Long actorId;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private UserRole actorRole;

    @Column(length = MAX_DETAIL)
    private String detail;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static final int MAX_DETAIL = 300;
}
