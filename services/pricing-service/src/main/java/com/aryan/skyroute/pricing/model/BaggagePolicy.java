package com.aryan.skyroute.pricing.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Free baggage; a fare has at most one policy. Weights are in kg. */
@Entity
@Table(name = "baggage_policies")
@Getter
@Setter
@NoArgsConstructor
public class BaggagePolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fare_id", nullable = false, unique = true, updatable = false)
    private Fare fare;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private int cabinPieces;

    @Column(precision = 5, scale = 2)
    private BigDecimal cabinWeightPerPiece;

    @Column(nullable = false)
    private int checkInPieces;

    @Column(precision = 5, scale = 2)
    private BigDecimal checkInWeightPerPiece;

    @Column(nullable = false)
    private boolean priorityBaggage;
}
