package com.aryan.skyroute.payment.config;

import com.aryan.skyroute.common.event.PaymentCompletedEvent;
import com.aryan.skyroute.common.event.PaymentFailedEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@EnableConfigurationProperties(RazorpaySettings.class)
public class PaymentConfig {

    /** The key is the booking id, so events of one booking stay in order. */
    @Bean
    public NewTopic paymentCompletedTopic() {
        return TopicBuilder.name(PaymentCompletedEvent.TOPIC).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic paymentFailedTopic() {
        return TopicBuilder.name(PaymentFailedEvent.TOPIC).partitions(3).replicas(1).build();
    }
}
