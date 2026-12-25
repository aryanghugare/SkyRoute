package com.aryan.skyroute.flightops.controller;

import com.aryan.skyroute.common.dto.FlightInstanceResponse;
import com.aryan.skyroute.common.dto.FlightResponse;
import com.aryan.skyroute.flightops.service.FlightInstanceService;
import com.aryan.skyroute.flightops.service.FlightService;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/** For other services through Feign; the gateway has no route here. */
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InternalFlightController {

    private final FlightService flights;
    private final FlightInstanceService instances;

    @GetMapping("/flights/{id}")
    public FlightResponse flight(@PathVariable Long id) {
        return flights.get(id);
    }

    @GetMapping("/flight-instances/{id}")
    public FlightInstanceResponse instance(@PathVariable Long id) {
        return instances.get(id);
    }

    @GetMapping("/flight-instances")
    public List<FlightInstanceResponse> instances(@RequestParam @Size(max = 100) Set<Long> ids) {
        return instances.getAll(ids);
    }
}
