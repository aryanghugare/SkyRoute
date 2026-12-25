package com.aryan.skyroute.flightops.dto;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.LocalDateTimeField;
import jakarta.persistence.criteria.Predicate;

import java.time.LocalDateTime;

/** Part of the day, in the local time of the airport. */
public enum TimeWindow {
    MORNING(6, 12),
    AFTERNOON(12, 18),
    EVENING(18, 21),
    /** 21:00 to 06:00. */
    NIGHT(21, 6);

    private final int fromHour;
    private final int toHour;

    TimeWindow(int fromHour, int toHour) {
        this.fromHour = fromHour;
        this.toHour = toHour;
    }

    public Predicate contains(CriteriaBuilder cb, Expression<LocalDateTime> time) {
        Expression<Integer> hour = cb.extract(LocalDateTimeField.HOUR, time);
        Predicate afterStart = cb.greaterThanOrEqualTo(hour, fromHour);
        Predicate beforeEnd = cb.lessThan(hour, toHour);
        return fromHour < toHour ? cb.and(afterStart, beforeEnd) : cb.or(afterStart, beforeEnd);
    }
}
