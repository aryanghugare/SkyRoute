package com.aryan.skyroute.gateway.config;

import org.apache.hc.client5.http.impl.DefaultHttpRequestRetryStrategy;
import org.apache.hc.core5.http.HttpResponse;
import org.apache.hc.core5.http.protocol.HttpContext;
import org.apache.hc.core5.util.TimeValue;
import org.springframework.boot.http.client.HttpComponentsClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.autoconfigure.ClientHttpRequestFactoryBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Apache HttpClient repeats every GET that was answered with 503, after waiting a second. That would
 * double the load on a service that is already struggling, so an answer is passed on as it is.
 * Broken connections are still retried once.
 */
@Configuration
public class HttpClientConfig {

    @Bean
    public ClientHttpRequestFactoryBuilderCustomizer<HttpComponentsClientHttpRequestFactoryBuilder> noRetryOn503() {
        return builder -> builder.withHttpClientCustomizer(
                client -> client.setRetryStrategy(new RetryBrokenConnectionsOnly()));
    }

    private static class RetryBrokenConnectionsOnly extends DefaultHttpRequestRetryStrategy {

        RetryBrokenConnectionsOnly() {
            super(1, TimeValue.ZERO_MILLISECONDS);
        }

        @Override
        public boolean retryRequest(HttpResponse response, int execCount, HttpContext context) {
            return false;
        }
    }
}
