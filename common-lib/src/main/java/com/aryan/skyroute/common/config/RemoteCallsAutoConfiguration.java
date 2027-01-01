package com.aryan.skyroute.common.config;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.http.converter.autoconfigure.ClientHttpMessageConvertersCustomizer;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.cloud.openfeign.CircuitBreakerNameResolver;
import org.springframework.cloud.openfeign.FeignAutoConfiguration;
import org.springframework.cloud.openfeign.support.FeignHttpMessageConverters;
import org.springframework.cloud.openfeign.support.HttpMessageConverterCustomizer;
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

    /**
     * The converters that read the answers of other services, built here once at startup and shared by all
     * Feign clients. Spring Cloud OpenFeign 5.0.1 builds them on the first call of each client without a
     * lock: when two requests made that first call at the same moment, one of them saw an empty list and
     * failed with "'messageConverters' must not be empty". Later versions build the list under a lock, so
     * this bean can go once the Spring Cloud version is raised.
     */
    @Bean
    public FeignHttpMessageConverters feignHttpMessageConverters(
            ObjectProvider<ClientHttpMessageConvertersCustomizer> customizers,
            ObjectProvider<HttpMessageConverterCustomizer> cloudCustomizers) {
        FeignHttpMessageConverters converters = new FeignHttpMessageConverters(customizers, cloudCustomizers);
        converters.getConverters();
        return converters;
    }
}
