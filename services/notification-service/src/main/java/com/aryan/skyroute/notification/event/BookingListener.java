package com.aryan.skyroute.notification.event;

import com.aryan.skyroute.common.event.BookingConfirmedEvent;
import com.aryan.skyroute.notification.service.ConfirmationMailer;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * If the mail server is down, the event is retried and then moves to booking.confirmed-dlt. The booking
 * itself is not affected. In rare cases Kafka delivers an event twice and the traveler gets two mails.
 */
@Component
@RequiredArgsConstructor
public class BookingListener {

    private final ConfirmationMailer mailer;

    @KafkaListener(topics = BookingConfirmedEvent.TOPIC)
    public void onBookingConfirmed(BookingConfirmedEvent event) {
        mailer.send(event);
    }
}
