package com.aryan.skyroute.common.event;

import com.aryan.skyroute.common.enums.CabinClassType;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Events cross service boundaries as JSON, so nothing may get lost on the way (amounts above all). */
class EventJsonTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void bookingConfirmedSurvivesARoundTrip() {
        BookingConfirmedEvent event = BookingConfirmedEvent.builder()
                .eventId("e-1").bookingId(7L).bookingReference("SR7K2P")
                .passengers(List.of(new BookedPassenger("Asha Rao", true, "TKT-1", "12A")))
                .seatInstanceIds(List.of(201L))
                .cabinClass(CabinClassType.ECONOMY)
                .departureTime(LocalDateTime.of(2027, 1, 15, 6, 30))
                .totalAmount(new BigDecimal("5499.10")).currency("INR")
                .confirmedAt(Instant.parse("2027-01-10T10:00:00Z"))
                .build();

        assertThat(json.readValue(json.writeValueAsString(event), BookingConfirmedEvent.class)).isEqualTo(event);
    }
}
