package com.aryan.skyroute.seat.model;

import com.aryan.skyroute.common.enums.SeatType;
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

@Entity
@Table(name = "seats", uniqueConstraints = @UniqueConstraint(columnNames = {"seat_map_id", "seat_number"}))
@Getter
@Setter
@NoArgsConstructor
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_map_id", nullable = false)
    private SeatMap seatMap;

    @Column(name = "seat_number", nullable = false, length = 5)
    private String seatNumber;

    @Column(nullable = false)
    private int rowNumber;

    @Column(nullable = false, length = 1)
    private String columnLetter;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private SeatType type;

    @Column(nullable = false)
    private boolean extraLegroom;

    /** Never sold, e.g. a crew seat. */
    @Column(nullable = false)
    private boolean blocked;

    /** Added to the fare. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal surcharge;
}
