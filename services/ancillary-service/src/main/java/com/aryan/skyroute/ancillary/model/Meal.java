package com.aryan.skyroute.ancillary.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A meal on the menu of an airline. Which flights offer it, and the price, is in FlightMeal. */
@Entity
@Table(name = "meals", uniqueConstraints = @UniqueConstraint(columnNames = {"airline_id", "code"}))
@Getter
@Setter
@NoArgsConstructor
public class Meal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "airline_id", nullable = false, updatable = false)
    private Long airlineId;

    /** The airline's own code, e.g. VGML. */
    @Column(nullable = false, length = 10)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 50)
    private String mealType;

    @Column(length = 200)
    private String dietaryInfo;

    @Column(length = 2000)
    private String ingredients;

    @Column(length = 500)
    private String imageUrl;

    /** False takes it off sale on all flights at once. */
    @Column(nullable = false)
    private boolean available;

    /** How long before departure it must be ordered; empty means any time. */
    private Integer advanceBookingHours;

    @Column(nullable = false)
    private int displayOrder;
}
