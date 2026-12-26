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

/** Change and cancellation rules; a fare has at most one set. */
@Entity
@Table(name = "fare_rules")
@Getter
@Setter
@NoArgsConstructor
public class FareRules {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fare_id", nullable = false, unique = true, updatable = false)
    private Fare fare;

    @Column(nullable = false, length = 100)
    private String ruleName;

    @Column(nullable = false)
    private boolean refundable;

    @Column(nullable = false)
    private boolean changeable;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal changeFee;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal cancellationFee;

    /** Last day before departure on which a refund is possible. */
    private Integer refundDeadlineDays;

    /** Last hour before departure in which a change is possible. */
    private Integer changeDeadlineHours;
}
