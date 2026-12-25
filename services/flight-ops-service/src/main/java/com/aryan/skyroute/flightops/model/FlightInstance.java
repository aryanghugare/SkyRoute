package com.aryan.skyroute.flightops.model;

import com.aryan.skyroute.common.enums.FlightStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDateTime;

/**
 * One departure of a flight. Local times are what a ticket shows; the instants are the same moments
 * in UTC, needed to compare times across zones (duration, "already departed", overlaps).
 *
 * <p>How many seats are free is not stored here: seat-service owns the seats.
 */
@Entity
@Table(name = "flight_instances", indexes = {
        @Index(name = "idx_flight_instances_route", columnList = "departure_airport_id, arrival_airport_id, departure_time"),
        @Index(name = "idx_flight_instances_airline", columnList = "airline_id, departure_at"),
        @Index(name = "idx_flight_instances_flight", columnList = "flight_id")})
@Getter
@Setter
@NoArgsConstructor
public class FlightInstance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_id", nullable = false, updatable = false)
    private Flight flight;

    /** Empty for a single departure added by hand. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id", updatable = false)
    private FlightSchedule schedule;

    // Copied from the flight: search filters on them without a join, and later edits of the
    // flight do not change departures that were already sold.

    @Column(name = "airline_id", nullable = false, updatable = false)
    private Long airlineId;

    @Column(nullable = false, updatable = false)
    private Long aircraftId;

    @Column(name = "departure_airport_id", nullable = false, updatable = false)
    private Long departureAirportId;

    @Column(name = "arrival_airport_id", nullable = false, updatable = false)
    private Long arrivalAirportId;

    @Column(name = "departure_time", nullable = false)
    private LocalDateTime departureTime;

    @Column(nullable = false)
    private LocalDateTime arrivalTime;

    @Column(name = "departure_at", nullable = false)
    private Instant departureAt;

    @Column(nullable = false)
    private Instant arrivalAt;

    @Column(nullable = false)
    private int durationMinutes;

    @Column(nullable = false)
    private int totalSeats;

    @Column(length = 10)
    private String terminal;

    @Column(length = 10)
    private String gate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FlightStatus status = FlightStatus.SCHEDULED;

    @Version
    private long version;

    public boolean overlaps(Instant from, Instant to) {
        return departureAt.isBefore(to) && arrivalAt.isAfter(from);
    }
}
