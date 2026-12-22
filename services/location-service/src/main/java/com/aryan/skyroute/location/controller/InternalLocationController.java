package com.aryan.skyroute.location.controller;

import com.aryan.skyroute.common.dto.AirportResponse;
import com.aryan.skyroute.location.service.AirportService;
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
@RequestMapping("/internal/airports")
@RequiredArgsConstructor
public class InternalLocationController {

    private final AirportService airports;

    @GetMapping("/{id}")
    public AirportResponse get(@PathVariable Long id) {
        return airports.get(id);
    }

    /** Several airports in one call, so a page of flights does not need one call per airport. */
    @GetMapping
    public List<AirportResponse> getAll(@RequestParam @Size(max = 200) Set<Long> ids) {
        return airports.getAll(ids);
    }
}
