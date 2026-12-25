package com.aryan.skyroute.flightops.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.FlightInstanceResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.flightops.dto.FlightInstanceRequest;
import com.aryan.skyroute.flightops.dto.FlightInstanceUpdateRequest;
import com.aryan.skyroute.flightops.service.FlightInstanceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Departures. Anyone logged in can read a single one; the rest is for the airline. */
@RestController
@RequestMapping("/api/flight-instances")
@RequiredArgsConstructor
public class FlightInstanceController {

    private final FlightInstanceService instances;

    @GetMapping("/{id}")
    public ApiResponse<FlightInstanceResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(instances.get(id));
    }

    @GetMapping
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<PageResponse<FlightInstanceResponse>> list(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam(required = false) Long flightId,
            @RequestParam(required = false) Long departureAirportId,
            @RequestParam(required = false) Long arrivalAirportId,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(
                instances.listOwn(user, flightId, departureAirportId, arrivalAirportId, date, page, size));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FlightInstanceResponse> create(@AuthenticationPrincipal CurrentUser user,
                                                      @Valid @RequestBody FlightInstanceRequest request) {
        return ApiResponse.ok("Departure created", instances.create(user, request));
    }

    /** Gate, terminal, delay or cancellation. */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FlightInstanceResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                                      @Valid @RequestBody FlightInstanceUpdateRequest request) {
        return ApiResponse.ok("Departure updated", instances.update(user, id, request));
    }
}
