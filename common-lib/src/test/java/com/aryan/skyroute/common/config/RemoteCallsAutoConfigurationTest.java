package com.aryan.skyroute.common.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.boot.http.converter.autoconfigure.ClientHttpMessageConvertersCustomizer;
import org.springframework.cloud.openfeign.support.FeignHttpMessageConverters;
import org.springframework.cloud.openfeign.support.HttpMessageConverterCustomizer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

class RemoteCallsAutoConfigurationTest {

    @Test
    void manyFirstCallsAtTheSameMomentAllGetTheCompleteConverters() throws Exception {
        DefaultListableBeanFactory noCustomizers = new DefaultListableBeanFactory();
        FeignHttpMessageConverters converters = new RemoteCallsAutoConfiguration().feignHttpMessageConverters(
                noCustomizers.getBeanProvider(ClientHttpMessageConvertersCustomizer.class),
                noCustomizers.getBeanProvider(HttpMessageConverterCustomizer.class));

        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> sizes = new ArrayList<>();
        try (ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 200; i++) {
                sizes.add(threads.submit(() -> {
                    start.await();
                    return converters.getConverters().size();
                }));
            }
            start.countDown();
            int complete = converters.getConverters().size();
            assertThat(complete).isPositive();
            for (Future<Integer> size : sizes) {
                assertThat(size.get()).isEqualTo(complete);
            }
        }
    }
}
