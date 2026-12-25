package com.aryan.skyroute.flightops.service;

import com.aryan.skyroute.common.exception.BadRequestException;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** A local departure and arrival, turned into real moments with the time zones of the two airports. */
public record FlightTimes(LocalDateTime departure, LocalDateTime arrival, Instant departureAt, Instant arrivalAt) {

    private static final Duration LONGEST = Duration.ofHours(24);

    public static FlightTimes of(LocalDateTime departure, String departureZone,
                                 LocalDateTime arrival, String arrivalZone) {
        // A local time that does not exist (clocks going forward) is moved forward by java.time.
        ZonedDateTime from = departure.atZone(ZoneId.of(departureZone));
        ZonedDateTime to = arrival.atZone(ZoneId.of(arrivalZone));
        Duration duration = Duration.between(from, to);
        if (duration.isNegative() || duration.isZero()) {
            throw new BadRequestException("The flight would land before it departs. Times are local to each airport; "
                    + "check the arrival day.");
        }
        if (duration.compareTo(LONGEST) > 0) {
            throw new BadRequestException("The flight would take more than 24 hours; check the times");
        }
        return new FlightTimes(from.toLocalDateTime(), to.toLocalDateTime(), from.toInstant(), to.toInstant());
    }

    public int durationMinutes() {
        return (int) Duration.between(departureAt, arrivalAt).toMinutes();
    }
}
