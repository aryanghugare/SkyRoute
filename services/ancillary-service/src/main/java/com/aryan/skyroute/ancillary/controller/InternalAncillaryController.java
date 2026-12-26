package com.aryan.skyroute.ancillary.controller;

import com.aryan.skyroute.ancillary.service.FlightMealService;
import com.aryan.skyroute.common.dto.FlightMealResponse;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/** For other services through Feign; the gateway has no route here. */
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InternalAncillaryController {

    private final FlightMealService flightMeals;

    @GetMapping("/flight-meals")
    public List<FlightMealResponse> flightMeals(@RequestParam @Size(max = 100) Set<Long> ids) {
        return flightMeals.getAll(ids);
    }
}
