package com.aryan.skyroute.booking.client;

import com.aryan.skyroute.common.dto.FlightInstanceResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "flight-ops-service", fallbackFactory = FlightClientFallback.class)
public interface FlightClient {

    @GetMapping("/internal/flight-instances/{id}")
    FlightInstanceResponse getFlightInstance(@PathVariable("id") Long id);
}
