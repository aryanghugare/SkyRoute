package com.aryan.skyroute.booking.config;

import com.aryan.skyroute.common.event.BookingConfirmedEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    /** The key is the booking id, so events of one booking stay in order. */
    @Bean
    public NewTopic bookingConfirmedTopic() {
        return TopicBuilder.name(BookingConfirmedEvent.TOPIC).partitions(3).replicas(1).build();
    }
}
