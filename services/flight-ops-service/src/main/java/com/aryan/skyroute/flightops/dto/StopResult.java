package com.aryan.skyroute.flightops.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Departures with held or booked seats are kept, so that no traveler loses a flight by accident. */
public record StopResult(FlightScheduleResponse schedule, int cancelled, List<LocalDateTime> keptWithBookings) {
}
