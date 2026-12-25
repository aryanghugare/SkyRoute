package com.aryan.skyroute.airline.controller;

import com.aryan.skyroute.airline.dto.AirlineRequest;
import com.aryan.skyroute.airline.dto.AirlineSummary;
import com.aryan.skyroute.airline.service.AirlineService;
import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.enums.AirlineStatus;
import com.aryan.skyroute.common.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/airlines")
@RequiredArgsConstructor
public class AirlineController {

    private final AirlineService airlines;

    /** Public: approved airlines, for the filter on the search page. */
    @GetMapping("/dropdown")
    public ApiResponse<List<AirlineSummary>> dropdown() {
        return ApiResponse.ok(airlines.listActive());
    }

    @GetMapping("/{id}")
    public ApiResponse<AirlineResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(airlines.get(id));
    }

    // ---- the owner's own airline ----

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<AirlineResponse> register(@AuthenticationPrincipal CurrentUser user,
                                                 @Valid @RequestBody AirlineRequest request) {
        return ApiResponse.ok("Airline registered; waiting for approval", airlines.register(user.id(), request));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<AirlineResponse> mine(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(airlines.getByOwner(user.id()));
    }

    @PutMapping("/mine")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<AirlineResponse> update(@AuthenticationPrincipal CurrentUser user,
                                               @Valid @RequestBody AirlineRequest request) {
        return ApiResponse.ok("Airline updated", airlines.update(user.id(), request));
    }

    @DeleteMapping("/mine")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public void withdraw(@AuthenticationPrincipal CurrentUser user) {
        airlines.withdraw(user.id());
    }

    // ---- system admin ----

    @GetMapping
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ApiResponse<PageResponse<AirlineResponse>> list(
            @RequestParam(required = false) AirlineStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(airlines.search(status, keyword, page, size));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ApiResponse<AirlineResponse> approve(@PathVariable Long id) {
        return ApiResponse.ok("Airline approved", airlines.changeStatus(id, AirlineStatus.ACTIVE));
    }

    @PostMapping("/{id}/suspend")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ApiResponse<AirlineResponse> suspend(@PathVariable Long id) {
        return ApiResponse.ok("Airline suspended", airlines.changeStatus(id, AirlineStatus.SUSPENDED));
    }

    @PostMapping("/{id}/ban")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ApiResponse<AirlineResponse> ban(@PathVariable Long id) {
        return ApiResponse.ok("Airline banned", airlines.changeStatus(id, AirlineStatus.BANNED));
    }
}
