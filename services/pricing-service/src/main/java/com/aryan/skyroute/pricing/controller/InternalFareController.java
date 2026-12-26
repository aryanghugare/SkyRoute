package com.aryan.skyroute.pricing.controller;

import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.pricing.service.FareService;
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
@RequestMapping("/internal/fares")
@RequiredArgsConstructor
public class InternalFareController {

    private final FareService fares;

    @GetMapping("/{id}")
    public FareResponse get(@PathVariable Long id) {
        return fares.get(id);
    }

    @GetMapping("/lowest")
    public List<FareResponse> lowest(@RequestParam @Size(max = 400) Set<Long> flightIds,
                                     @RequestParam CabinClassType cabinClass) {
        return fares.findLowest(flightIds, cabinClass);
    }
}
