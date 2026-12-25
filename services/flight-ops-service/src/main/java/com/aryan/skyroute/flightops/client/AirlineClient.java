package com.aryan.skyroute.flightops.client;

import com.aryan.skyroute.common.dto.AircraftResponse;
import com.aryan.skyroute.common.dto.AirlineResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;

@FeignClient(name = "airline-core-service", fallbackFactory = AirlineClientFallback.class)
public interface AirlineClient {

    @GetMapping("/internal/airlines")
    List<AirlineResponse> getAirlines(@RequestParam("ids") Collection<Long> ids);

    @GetMapping("/internal/airlines/by-owner/{ownerId}")
    AirlineResponse getAirlineByOwner(@PathVariable("ownerId") Long ownerId);

    @GetMapping("/internal/aircraft/{id}")
    AircraftResponse getAircraft(@PathVariable("id") Long id);

    @GetMapping("/internal/aircraft")
    List<AircraftResponse> getAircraft(@RequestParam("ids") Collection<Long> ids);
}
