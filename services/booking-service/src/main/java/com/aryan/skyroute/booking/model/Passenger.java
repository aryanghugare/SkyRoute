package com.aryan.skyroute.booking.model;

import com.aryan.skyroute.common.enums.Gender;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "passengers", indexes = {
        @Index(name = "idx_passengers_booking", columnList = "booking_id"),
        @Index(name = "idx_passengers_seat", columnList = "seat_instance_id")})
@Getter
@Setter
@NoArgsConstructor
public class Passenger {

    private static final int ADULT_AGE = 18;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, updatable = false)
    private Booking booking;

    @Column(nullable = false, length = 50)
    private String firstName;

    @Column(nullable = false, length = 50)
    private String lastName;

    @Column(nullable = false)
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Gender gender;

    @Column(length = 2)
    private String nationality;

    @Column(length = 20)
    private String passportNumber;

    @Column(nullable = false)
    private boolean wheelchair;

    @Column(name = "seat_instance_id", nullable = false, updatable = false)
    private Long seatInstanceId;

    @Column(nullable = false, updatable = false, length = 5)
    private String seatNumber;

    /** Empty until the booking is confirmed. */
    @OneToOne(mappedBy = "passenger", cascade = CascadeType.ALL)
    private Ticket ticket;

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public boolean isAdultOn(LocalDate date) {
        return !dateOfBirth.plusYears(ADULT_AGE).isAfter(date);
    }
}
