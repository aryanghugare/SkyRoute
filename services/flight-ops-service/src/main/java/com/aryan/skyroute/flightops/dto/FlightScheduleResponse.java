package com.aryan.skyroute.flightops.dto;

import com.aryan.skyroute.common.enums.RecurrenceType;
import lombok.Builder;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

@Builder
public record FlightScheduleResponse(
        Long id,
        Long flightId,
        String flightNumber,
        LocalTime departureTime,
        LocalTime arrivalTime,
        int arrivalDayOffset,
        LocalDate startDate,
        LocalDate endDate,
        RecurrenceType recurrenceType,
        Set<DayOfWeek> operatingDays,
        boolean active
) {
}
