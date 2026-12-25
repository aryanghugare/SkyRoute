package com.aryan.skyroute.flightops.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.FlightResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.flightops.dto.FlightRequest;
import com.aryan.skyroute.flightops.service.FlightService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Flights of the caller's airline. Anyone logged in can read a single flight. */
@RestController
@RequestMapping("/api/flights")
@RequiredArgsConstructor
public class FlightController {

    private final FlightService flights;

    @GetMapping("/{id}")
    public ApiResponse<FlightResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(flights.get(id));
    }

    @GetMapping
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<PageResponse<FlightResponse>> list(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam(required = false) Long departureAirportId,
            @RequestParam(required = false) Long arrivalAirportId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(flights.listOwn(user, departureAirportId, arrivalAirportId, page, size));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FlightResponse> create(@AuthenticationPrincipal CurrentUser user,
                                              @Valid @RequestBody FlightRequest request) {
        return ApiResponse.ok("Flight created", flights.create(user, request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FlightResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                              @Valid @RequestBody FlightRequest request) {
        return ApiResponse.ok("Flight updated", flights.update(user, id, request));
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FlightResponse> setActive(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                                 @RequestParam boolean value) {
        return ApiResponse.ok(value ? "Flight activated" : "Flight deactivated", flights.setActive(user, id, value));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        flights.delete(user, id);
    }
}
