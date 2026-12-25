package com.aryan.skyroute.flightops.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/** A flight number on a route, e.g. AI101 Delhi to Mumbai. It is flown on dates: FlightInstance. */
@Entity
@Table(name = "flights", indexes = @Index(name = "idx_flights_airline_id", columnList = "airline_id"))
@Getter
@Setter
@NoArgsConstructor
public class Flight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 6)
    private String flightNumber;

    // Airline, aircraft and airports live in other services, so there are no foreign keys.

    @Column(name = "airline_id", nullable = false, updatable = false)
    private Long airlineId;

    /** Used for new departures; existing ones keep the aircraft they were created with. */
    @Column(nullable = false)
    private Long aircraftId;

    @Column(nullable = false)
    private Long departureAirportId;

    @Column(nullable = false)
    private Long arrivalAirportId;

    /** An inactive flight gets no new departures and is not sold. */
    @Column(nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
