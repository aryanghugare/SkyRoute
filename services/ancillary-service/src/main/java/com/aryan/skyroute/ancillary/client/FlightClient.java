package com.aryan.skyroute.ancillary.client;

import com.aryan.skyroute.common.dto.FlightResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "flight-ops-service", fallbackFactory = FlightClientFallback.class)
public interface FlightClient {

    @GetMapping("/internal/flights/{id}")
    FlightResponse getFlight(@PathVariable("id") Long id);
}
