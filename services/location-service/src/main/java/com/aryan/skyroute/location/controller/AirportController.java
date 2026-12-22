package com.aryan.skyroute.location.controller;

import com.aryan.skyroute.common.dto.AirportResponse;
import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.location.dto.AirportRequest;
import com.aryan.skyroute.location.dto.BulkResult;
import com.aryan.skyroute.location.service.AirportService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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

/** Reading is public, changing is for system admins. */
@RestController
@RequestMapping("/api/airports")
@RequiredArgsConstructor
public class AirportController {

    private final AirportService airports;

    @GetMapping
    public ApiResponse<List<AirportResponse>> list() {
        return ApiResponse.ok(airports.list());
    }

    @GetMapping("/{id}")
    public ApiResponse<AirportResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(airports.get(id));
    }

    @GetMapping("/city/{cityId}")
    public ApiResponse<List<AirportResponse>> listByCity(@PathVariable Long cityId) {
        return ApiResponse.ok(airports.listByCity(cityId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ApiResponse<AirportResponse> create(@Valid @RequestBody AirportRequest request) {
        return ApiResponse.ok("Airport added", airports.create(request));
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ApiResponse<BulkResult<AirportResponse>> createAll(
            @RequestBody @Size(min = 1, max = 500) List<@Valid AirportRequest> requests) {
        BulkResult<AirportResponse> result = airports.createAll(requests);
        return ApiResponse.ok(result.created().size() + " added, " + result.skipped().size() + " skipped", result);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ApiResponse<AirportResponse> update(@PathVariable Long id, @Valid @RequestBody AirportRequest request) {
        return ApiResponse.ok("Airport updated", airports.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public void delete(@PathVariable Long id) {
        airports.delete(id);
    }
}
