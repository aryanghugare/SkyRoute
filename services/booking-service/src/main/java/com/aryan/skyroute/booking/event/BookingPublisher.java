package com.aryan.skyroute.booking.event;

import com.aryan.skyroute.common.event.BookingConfirmedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Runs only after the commit, so nobody hears of a booking that was rolled back. */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingPublisher {

    private final KafkaTemplate<String, Object> kafka;

    @TransactionalEventListener
    public void publish(BookingConfirmedEvent event) {
        try {
            kafka.send(BookingConfirmedEvent.TOPIC, event.bookingId().toString(), event)
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            log.error("booking.confirmed for booking {} was not sent", event.bookingId(), error);
                        }
                    });
        } catch (RuntimeException e) {
            log.error("Kafka is down: booking.confirmed for booking {} was not sent", event.bookingId(), e);
        }
    }
}
