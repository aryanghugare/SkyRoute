package com.aryan.skyroute.ancillary.model;

import com.aryan.skyroute.common.enums.CabinClassType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** An extra offered in one cabin of one flight, with its price there. */
@Entity
@Table(name = "flight_cabin_ancillaries",
        uniqueConstraints = @UniqueConstraint(columnNames = {"flight_id", "cabin_class", "ancillary_id"}))
@Getter
@Setter
@NoArgsConstructor
public class FlightCabinAncillary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "flight_id", nullable = false, updatable = false)
    private Long flightId;

    /** The type and not the cabin id: it survives a change of aircraft. */
    @Enumerated(EnumType.STRING)
    @Column(name = "cabin_class", nullable = false, updatable = false, length = 20)
    private CabinClassType cabinClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ancillary_id", nullable = false, updatable = false)
    private Ancillary ancillary;

    /** For one piece; 0 if included in the fare. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /** The most one booking can add. */
    @Column(nullable = false)
    private int maxQuantity;

    @Column(nullable = false)
    private boolean includedInFare;

    @Column(nullable = false)
    private boolean available;
}
