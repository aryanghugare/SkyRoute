package com.aryan.skyroute.flightops.model;

import com.aryan.skyroute.common.enums.RecurrenceType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

/** The recurring plan a series of departures was created from. Times are local to each airport. */
@Entity
@Table(name = "flight_schedules", indexes = @Index(name = "idx_flight_schedules_flight_id", columnList = "flight_id"))
@Getter
@Setter
@NoArgsConstructor
public class FlightSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_id", nullable = false)
    private Flight flight;

    @Column(nullable = false)
    private LocalTime departureTime;

    @Column(nullable = false)
    private LocalTime arrivalTime;

    /** 1 = lands the next day; -1 = lands the day before (crossing the date line eastwards). */
    @Column(nullable = false)
    private int arrivalDayOffset;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecurrenceType recurrenceType;

    /** Only for CUSTOM. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "flight_schedule_days", joinColumns = @JoinColumn(name = "schedule_id"))
    @Column(name = "day_of_week", nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private Set<DayOfWeek> operatingDays = EnumSet.noneOf(DayOfWeek.class);

    /** False after the airline stopped the schedule. */
    @Column(nullable = false)
    private boolean active = true;

    public boolean operatesOn(LocalDate date) {
        if (date.isBefore(startDate) || date.isAfter(endDate)) {
            return false;
        }
        return switch (recurrenceType) {
            case NONE -> date.equals(startDate);
            case DAILY -> true;
            case WEEKLY -> date.getDayOfWeek() == startDate.getDayOfWeek();
            case CUSTOM -> operatingDays.contains(date.getDayOfWeek());
        };
    }
}
