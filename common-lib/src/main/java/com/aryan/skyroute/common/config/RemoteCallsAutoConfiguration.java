package com.aryan.skyroute.common.config;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.cloud.openfeign.CircuitBreakerNameResolver;
import org.springframework.cloud.openfeign.FeignAutoConfiguration;
import org.springframework.context.annotation.Bean;

import java.time.Duration;

/** Circuit breakers for Feign clients. Only active in services that have Feign on the classpath. */
@AutoConfiguration(before = FeignAutoConfiguration.class)
@ConditionalOnClass({FeignException.class, Resilience4JCircuitBreakerFactory.class})
public class RemoteCallsAutoConfiguration {

    /** One breaker per called service. The default is one per method, which reacts much later. */
    @Bean
    public CircuitBreakerNameResolver circuitBreakerNameResolver() {
        return (service, target, method) -> service;
    }

    /** Same limits as in the gateway. A 4xx is a normal answer, not a sign of a broken service. */
    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory> circuitBreakerDefaults() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowSize(20)
                .minimumNumberOfCalls(10)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(15))
                .permittedNumberOfCallsInHalfOpenState(3)
                .ignoreExceptions(FeignException.FeignClientException.class)
                .build();
        return factory -> factory.configureDefault(id -> new Resilience4JConfigBuilder(id)
                .circuitBreakerConfig(config)
                .timeLimiterConfig(TimeLimiterConfig.ofDefaults())
                .build());
    }
}
