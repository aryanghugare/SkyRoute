package com.aryan.skyroute.common.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What happens when a service fails to handle an event: 3 more tries, 2 seconds apart, then the
 * event moves to the dead-letter topic ("&lt;topic&gt;-dlt") so it is not lost and does not block the
 * events behind it. Unreadable events go there at once. Only active in services that use Kafka.
 */
@Slf4j
@AutoConfiguration(after = KafkaAutoConfiguration.class)
@ConditionalOnClass(KafkaTemplate.class)
public class KafkaErrorsAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public CommonErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> json) {
        // An unreadable event is still raw bytes and must be stored as it is, not as JSON.
        KafkaTemplate<?, ?> raw = new KafkaTemplate<>(json.getProducerFactory(),
                Map.of(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class));
        Map<Class<?>, KafkaOperations<?, ?>> templates = new LinkedHashMap<>();
        templates.put(byte[].class, raw);
        templates.put(Object.class, json);
        // Partition -1: let Kafka choose, the dead-letter topic may have fewer partitions.
        DeadLetterPublishingRecoverer deadLetters = new DeadLetterPublishingRecoverer(templates,
                (event, error) -> new TopicPartition(event.topic() + "-dlt", -1));
        return new DefaultErrorHandler((event, error) -> {
            log.error("Giving up on event {} from {}: {}", event.key(), event.topic(),
                    NestedExceptionUtils.getMostSpecificCause(error).toString());
            deadLetters.accept(event, error);
        }, new FixedBackOff(2000, 3));
    }
}
