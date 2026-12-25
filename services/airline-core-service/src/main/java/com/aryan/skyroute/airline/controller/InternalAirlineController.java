package com.aryan.skyroute.airline.controller;

import com.aryan.skyroute.airline.service.AircraftService;
import com.aryan.skyroute.airline.service.AirlineService;
import com.aryan.skyroute.common.dto.AircraftResponse;
import com.aryan.skyroute.common.dto.AirlineResponse;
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
public class InternalAirlineController {

    private final AirlineService airlines;
    private final AircraftService aircraft;

    @GetMapping("/airlines")
    public List<AirlineResponse> airlines(@RequestParam @Size(max = 200) Set<Long> ids) {
        return airlines.getAll(ids);
    }

    @GetMapping("/airlines/by-owner/{ownerId}")
    public AirlineResponse airlineByOwner(@PathVariable Long ownerId) {
        return airlines.getByOwner(ownerId);
    }

    /** Airlines that may sell right now, optionally only those of one alliance. */
    @GetMapping("/airlines/active-ids")
    public List<Long> activeAirlineIds(@RequestParam(required = false) String alliance) {
        return airlines.listActiveIds(alliance);
    }

    @GetMapping("/aircraft/{id}")
    public AircraftResponse aircraft(@PathVariable Long id) {
        return aircraft.get(id);
    }

    @GetMapping("/aircraft")
    public List<AircraftResponse> aircraft(@RequestParam @Size(max = 200) Set<Long> ids) {
        return aircraft.getAll(ids);
    }
}
