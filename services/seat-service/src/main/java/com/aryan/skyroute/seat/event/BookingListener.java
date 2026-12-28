package com.aryan.skyroute.seat.event;

import com.aryan.skyroute.common.event.BookingConfirmedEvent;
import com.aryan.skyroute.seat.service.SeatInstanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BookingListener {

    private final SeatInstanceService seats;

    @KafkaListener(topics = BookingConfirmedEvent.TOPIC)
    public void onBookingConfirmed(BookingConfirmedEvent event) {
        seats.markBooked(event.bookingReference(), event.seatInstanceIds());
    }
}
