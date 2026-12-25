package com.aryan.skyroute.flightops.config;

import com.aryan.skyroute.common.event.FlightInstanceCreatedEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    /** The key is the departure id, so events of one departure stay in order. */
    @Bean
    public NewTopic flightInstanceCreatedTopic() {
        return TopicBuilder.name(FlightInstanceCreatedEvent.TOPIC).partitions(3).replicas(1).build();
    }
}
