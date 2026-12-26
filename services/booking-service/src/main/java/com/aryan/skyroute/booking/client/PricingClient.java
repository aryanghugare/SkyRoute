package com.aryan.skyroute.booking.client;

import com.aryan.skyroute.common.dto.FareResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "pricing-service", fallbackFactory = PricingClientFallback.class)
public interface PricingClient {

    @GetMapping("/internal/fares/{id}")
    FareResponse getFare(@PathVariable("id") Long id);
}
