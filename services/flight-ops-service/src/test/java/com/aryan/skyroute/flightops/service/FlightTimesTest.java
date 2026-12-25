package com.aryan.skyroute.flightops.service;

import com.aryan.skyroute.common.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FlightTimesTest {

    @ParameterizedTest
    @CsvSource({
            "2027-01-10T08:00, Asia/Kolkata,     2027-01-10T10:10, Asia/Kolkata,        130",
            "2027-01-10T14:00, Asia/Kolkata,     2027-01-10T18:30, Europe/London,       600",
            "2027-07-10T14:00, Asia/Kolkata,     2027-07-10T18:30, Europe/London,       540",
            "2027-01-10T17:00, Asia/Tokyo,       2027-01-10T10:00, America/Los_Angeles, 600",
            "2027-01-10T01:00, Pacific/Auckland, 2027-01-09T17:00, America/Los_Angeles, 780"})
    void durationUsesTheZonesOfBothAirports(LocalDateTime departure, String from, LocalDateTime arrival, String to,
                                            int minutes) {
        assertThat(FlightTimes.of(departure, from, arrival, to).durationMinutes()).isEqualTo(minutes);
    }

    @Test
    void impossibleTimesAreRejected() {
        LocalDateTime evening = LocalDateTime.of(2027, 1, 10, 23, 0);
        assertThatThrownBy(() -> FlightTimes.of(evening, "Asia/Kolkata", evening.minusHours(21), "Asia/Kolkata"))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("land before");
        assertThatThrownBy(() -> FlightTimes.of(evening, "Asia/Kolkata", evening.plusHours(25), "Asia/Kolkata"))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("24 hours");
    }
}
