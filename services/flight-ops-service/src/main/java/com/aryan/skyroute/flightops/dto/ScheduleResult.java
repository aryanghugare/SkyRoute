package com.aryan.skyroute.flightops.dto;

import java.time.LocalDateTime;
import java.util.List;

/** What creating a schedule did: dates that could not be used are reported, not silently dropped. */
public record ScheduleResult(FlightScheduleResponse schedule, int departuresCreated, List<SkippedDeparture> skipped) {

    public record SkippedDeparture(LocalDateTime departureTime, String reason) {
    }
}
