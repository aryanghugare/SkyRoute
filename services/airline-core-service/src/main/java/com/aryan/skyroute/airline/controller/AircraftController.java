package com.aryan.skyroute.airline.controller;

import com.aryan.skyroute.airline.dto.AircraftRequest;
import com.aryan.skyroute.airline.service.AircraftService;
import com.aryan.skyroute.common.dto.AircraftResponse;
import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** An airline owner's fleet. */
@RestController
@RequestMapping("/api/aircrafts")
@PreAuthorize("hasRole('AIRLINE_OWNER')")
@RequiredArgsConstructor
public class AircraftController {

    private final AircraftService aircraft;

    @GetMapping
    public ApiResponse<List<AircraftResponse>> list(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(aircraft.listByOwner(user.id()));
    }

    @GetMapping("/{id}")
    public ApiResponse<AircraftResponse> get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(aircraft.getOwn(user.id(), id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AircraftResponse> create(@AuthenticationPrincipal CurrentUser user,
                                                @Valid @RequestBody AircraftRequest request) {
        return ApiResponse.ok("Aircraft added", aircraft.create(user.id(), request));
    }

    @PutMapping("/{id}")
    public ApiResponse<AircraftResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                                @Valid @RequestBody AircraftRequest request) {
        return ApiResponse.ok("Aircraft updated", aircraft.update(user.id(), id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<AircraftResponse> retire(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok("Aircraft retired", aircraft.retire(user.id(), id));
    }
}
