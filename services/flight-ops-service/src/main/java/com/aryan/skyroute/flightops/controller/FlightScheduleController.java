package com.aryan.skyroute.flightops.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.flightops.dto.FlightScheduleRequest;
import com.aryan.skyroute.flightops.dto.FlightScheduleResponse;
import com.aryan.skyroute.flightops.dto.ScheduleResult;
import com.aryan.skyroute.flightops.dto.StopResult;
import com.aryan.skyroute.flightops.service.FlightScheduleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/flight-schedules")
@PreAuthorize("hasRole('AIRLINE_OWNER')")
@RequiredArgsConstructor
public class FlightScheduleController {

    private final FlightScheduleService schedules;

    @GetMapping
    public ApiResponse<List<FlightScheduleResponse>> list(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(schedules.listOwn(user));
    }

    @GetMapping("/{id}")
    public ApiResponse<FlightScheduleResponse> get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(schedules.getOwn(user, id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ScheduleResult> create(@AuthenticationPrincipal CurrentUser user,
                                              @Valid @RequestBody FlightScheduleRequest request) {
        ScheduleResult result = schedules.create(user, request);
        return ApiResponse.ok(result.departuresCreated() + " departures created, "
                + result.skipped().size() + " skipped", result);
    }

    /** Stops the schedule and cancels its departures that are still to come and have no bookings. */
    @DeleteMapping("/{id}")
    public ApiResponse<StopResult> stop(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        StopResult result = schedules.stop(user, id);
        return ApiResponse.ok(result.cancelled() + " departures cancelled, "
                + result.keptWithBookings().size() + " kept because they have bookings", result);
    }
}
