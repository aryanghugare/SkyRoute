package com.aryan.skyroute.booking.event;

import com.aryan.skyroute.booking.service.BookingService;
import com.aryan.skyroute.common.event.PaymentCompletedEvent;
import com.aryan.skyroute.common.event.PaymentFailedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * How a payment ended. The two topics are read independently, so a failed attempt can arrive after the
 * successful one that followed it; BookingService handles any order and any repetition.
 */
@Component
@RequiredArgsConstructor
public class PaymentListener {

    private final BookingService bookings;

    @KafkaListener(topics = PaymentCompletedEvent.TOPIC)
    public void onCompleted(PaymentCompletedEvent event) {
        bookings.paymentCompleted(event.bookingId(), event.razorpayPaymentId());
    }

    @KafkaListener(topics = PaymentFailedEvent.TOPIC)
    public void onFailed(PaymentFailedEvent event) {
        bookings.paymentFailed(event.bookingId(), event.reason());
    }
}
