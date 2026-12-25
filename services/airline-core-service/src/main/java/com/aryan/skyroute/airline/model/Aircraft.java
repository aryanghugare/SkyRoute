package com.aryan.skyroute.airline.model;

import com.aryan.skyroute.common.enums.AircraftStatus;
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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "aircraft", indexes = @Index(name = "idx_aircraft_airline_id", columnList = "airline_id"))
@Getter
@Setter
@NoArgsConstructor
public class Aircraft {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "airline_id", nullable = false, updatable = false)
    private Airline airline;

    /** Registration, e.g. VT-ANA: unique worldwide. */
    @Column(nullable = false, unique = true, length = 10)
    private String code;

    @Column(nullable = false, length = 50)
    private String model;

    @Column(nullable = false, length = 50)
    private String manufacturer;

    @Column(nullable = false)
    private int economySeats;

    @Column(nullable = false)
    private int premiumEconomySeats;

    @Column(nullable = false)
    private int businessSeats;

    @Column(nullable = false)
    private int firstClassSeats;

    private Integer rangeKm;

    private Integer cruisingSpeedKmh;

    private Integer yearOfManufacture;

    private LocalDate nextMaintenanceDate;

    /** An airport in location-service. */
    private Long currentAirportId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AircraftStatus status = AircraftStatus.ACTIVE;

    /** Always the sum of the cabins, so the two can never disagree. */
    public int getSeatingCapacity() {
        return economySeats + premiumEconomySeats + businessSeats + firstClassSeats;
    }
}
