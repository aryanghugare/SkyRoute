package com.aryan.skyroute.flightops.dto;

import com.aryan.skyroute.common.enums.RecurrenceType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/**
 * NONE = once on startDate, DAILY = every day, WEEKLY = every week on the weekday of startDate,
 * CUSTOM = on the chosen operatingDays. Times are local to each airport;
 * arrivalDayOffset is 0 (same day) if left out.
 */
public record FlightScheduleRequest(
        @NotNull(message = "Flight is required") Long flightId,
        @NotNull(message = "Departure time is required") LocalTime departureTime,
        @NotNull(message = "Arrival time is required") LocalTime arrivalTime,
        @Min(-1) @Max(2) Integer arrivalDayOffset,
        @NotNull(message = "Start date is required") LocalDate startDate,
        @NotNull(message = "End date is required") LocalDate endDate,
        @NotNull(message = "Recurrence is required") RecurrenceType recurrenceType,
        Set<DayOfWeek> operatingDays,
        @Size(max = 10) String terminal,
        @Size(max = 10) String gate
) {

    public FlightScheduleRequest {
        arrivalDayOffset = arrivalDayOffset == null ? 0 : arrivalDayOffset;
    }
}
