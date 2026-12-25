package com.aryan.skyroute.seat.model;

import com.aryan.skyroute.common.enums.CabinClassType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One cabin of one aircraft, e.g. the business class of VT-ANA. */
@Entity
@Table(name = "cabin_classes", uniqueConstraints = @UniqueConstraint(columnNames = {"aircraft_id", "type"}))
@Getter
@Setter
@NoArgsConstructor
public class CabinClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Airline and aircraft live in airline-core-service, so there are no foreign keys.

    @Column(nullable = false, updatable = false)
    private Long airlineId;

    @Column(name = "aircraft_id", nullable = false, updatable = false)
    private Long aircraftId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, updatable = false, length = 20)
    private CabinClassType type;

    private String description;

    private Integer seatPitchInches;

    private Integer seatWidthInches;
}
