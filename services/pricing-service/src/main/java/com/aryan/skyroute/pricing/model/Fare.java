package com.aryan.skyroute.pricing.model;

import com.aryan.skyroute.common.dto.FareBenefits;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.FareType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

/** The price of one cabin on one flight, e.g. "Saver" in economy on AI101. */
@Entity
@Table(name = "fares",
        uniqueConstraints = @UniqueConstraint(columnNames = {"flight_id", "cabin_class", "name"}),
        indexes = @Index(name = "idx_fares_airline_id", columnList = "airline_id"))
@Getter
@Setter
@NoArgsConstructor
public class Fare {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FareType type;

    @Column(name = "airline_id", nullable = false, updatable = false)
    private Long airlineId;

    @Column(name = "flight_id", nullable = false, updatable = false)
    private Long flightId;

    /** The cabin the fare was created for. Lookups use the type: it survives a change of aircraft. */
    @Column(nullable = false, updatable = false)
    private Long cabinClassId;

    @Enumerated(EnumType.STRING)
    @Column(name = "cabin_class", nullable = false, updatable = false, length = 20)
    private CabinClassType cabinClass;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal baseFare;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal taxesAndFees;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal airlineFees;

    /** Only ever shown, never searched, so one JSON column instead of seventeen. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private FareBenefits benefits;

    @OneToOne(mappedBy = "fare", cascade = CascadeType.ALL, orphanRemoval = true)
    private FareRules rules;

    @OneToOne(mappedBy = "fare", cascade = CascadeType.ALL, orphanRemoval = true)
    private BaggagePolicy baggagePolicy;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    /** What one passenger pays. Calculated, so it can never disagree with its parts. */
    public BigDecimal getTotalPrice() {
        return baseFare.add(taxesAndFees).add(airlineFees);
    }
}
