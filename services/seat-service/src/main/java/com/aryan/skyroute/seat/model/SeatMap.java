package com.aryan.skyroute.seat.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Where the seats of a cabin are. Only a template: every departure gets its own copy of the seats. */
@Entity
@Table(name = "seat_maps")
@Getter
@Setter
@NoArgsConstructor
public class SeatMap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cabin_class_id", nullable = false, unique = true, updatable = false)
    private CabinClass cabinClass;

    @Column(nullable = false, length = 100)
    private String name;

    /** Seats between the aisles, left to right: 3-3 or 3-4-3. */
    @Column(nullable = false, length = 10)
    private String layout;

    /** Economy usually starts behind business class, e.g. at row 5. */
    @Column(nullable = false)
    private int firstRow;

    @Column(nullable = false)
    private int totalRows;

    @OneToMany(mappedBy = "seatMap", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("rowNumber, columnLetter")
    private List<Seat> seats = new ArrayList<>();

    public int getLastRow() {
        return firstRow + totalRows - 1;
    }
}
