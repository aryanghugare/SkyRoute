package com.aryan.skyroute.seat.event;

import com.aryan.skyroute.common.event.FlightInstanceCreatedEvent;
import com.aryan.skyroute.seat.service.SeatInstanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class FlightInstanceListener {

    private final SeatInstanceService seats;

    @KafkaListener(topics = FlightInstanceCreatedEvent.TOPIC)
    public void onDepartureCreated(FlightInstanceCreatedEvent event) {
        int created = seats.createSeats(event.flightInstanceId(), event.aircraftId());
        log.info("Departure {}: {} seats created", event.flightInstanceId(), created);
    }
}
