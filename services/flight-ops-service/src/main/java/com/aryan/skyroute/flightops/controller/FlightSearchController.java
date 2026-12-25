package com.aryan.skyroute.flightops.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.FlightInstanceResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.flightops.dto.FlightSearchRequest;
import com.aryan.skyroute.flightops.service.FlightSearchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

/** Public: anyone can search without an account. */
@RestController
@RequiredArgsConstructor
public class FlightSearchController {

    private final FlightSearchService search;

    @GetMapping("/api/flights/search")
    public ApiResponse<PageResponse<FlightInstanceResponse>> search(
            @ParameterObject @Valid @ModelAttribute FlightSearchRequest request) {
        return ApiResponse.ok(search.search(request));
    }
}
