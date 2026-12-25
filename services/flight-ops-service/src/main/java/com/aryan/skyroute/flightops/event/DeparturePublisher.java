package com.aryan.skyroute.flightops.event;

import com.aryan.skyroute.common.event.FlightInstanceCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Tells seat-service about new departures. Runs only after the commit, so seats are never created
 * for a departure that was rolled back.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeparturePublisher {

    private final KafkaTemplate<String, Object> kafka;

    @TransactionalEventListener
    public void publish(DeparturesCreated departures) {
        for (FlightInstanceCreatedEvent event : departures.events()) {
            try {
                kafka.send(FlightInstanceCreatedEvent.TOPIC, event.flightInstanceId().toString(), event)
                        .whenComplete((result, error) -> {
                            if (error != null) {
                                log.error("Event for departure {} was not sent", event.flightInstanceId(), error);
                            }
                        });
            } catch (RuntimeException e) {
                // Kafka is unreachable: the others would only wait for the same timeout again.
                log.error("Kafka is down; no events sent from departure {} on", event.flightInstanceId(), e);
                return;
            }
        }
    }
}
