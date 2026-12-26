package com.aryan.skyroute.payment.event;

import com.aryan.skyroute.common.event.PaymentCompletedEvent;
import com.aryan.skyroute.common.event.PaymentFailedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Tells booking-service how a payment ended. Runs only after the commit, so an event is never sent for
 * a change that was rolled back.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentPublisher {

    private final KafkaTemplate<String, Object> kafka;

    @TransactionalEventListener
    public void publish(PaymentCompletedEvent event) {
        send(PaymentCompletedEvent.TOPIC, event.bookingId(), event);
    }

    @TransactionalEventListener
    public void publish(PaymentFailedEvent event) {
        send(PaymentFailedEvent.TOPIC, event.bookingId(), event);
    }

    private void send(String topic, Long bookingId, Object event) {
        try {
            kafka.send(topic, bookingId.toString(), event).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("{} for booking {} was not sent", topic, bookingId, error);
                }
            });
        } catch (RuntimeException e) {
            log.error("Kafka is down: {} for booking {} was not sent", topic, bookingId, e);
        }
    }
}
