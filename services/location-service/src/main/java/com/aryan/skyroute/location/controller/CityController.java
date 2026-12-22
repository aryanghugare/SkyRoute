package com.aryan.skyroute.location.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.CityResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.location.dto.BulkResult;
import com.aryan.skyroute.location.dto.CityRequest;
import com.aryan.skyroute.location.service.CityService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Reading is public, changing is for system admins. */
@RestController
@RequestMapping("/api/cities")
@RequiredArgsConstructor
public class CityController {

    private final CityService cities;

    @GetMapping
    public ApiResponse<PageResponse<CityResponse>> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(cities.list(page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<CityResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(cities.get(id));
    }

    /** Part of the city or country name, or the exact city code. */
    @GetMapping("/search")
    public ApiResponse<PageResponse<CityResponse>> search(
            @RequestParam @NotBlank String keyword,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(cities.search(keyword, page, size));
    }

    @GetMapping("/country/{countryCode}")
    public ApiResponse<PageResponse<CityResponse>> listByCountry(
            @PathVariable String countryCode,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(cities.listByCountry(countryCode, page, size));
    }

    @GetMapping("/exists/{cityCode}")
    public ApiResponse<Boolean> exists(@PathVariable String cityCode) {
        return ApiResponse.ok(cities.exists(cityCode));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ApiResponse<CityResponse> create(@Valid @RequestBody CityRequest request) {
        return ApiResponse.ok("City added", cities.create(request));
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ApiResponse<BulkResult<CityResponse>> createAll(
            @RequestBody @Size(min = 1, max = 500) List<@Valid CityRequest> requests) {
        BulkResult<CityResponse> result = cities.createAll(requests);
        return ApiResponse.ok(result.created().size() + " added, " + result.skipped().size() + " skipped", result);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ApiResponse<CityResponse> update(@PathVariable Long id, @Valid @RequestBody CityRequest request) {
        return ApiResponse.ok("City updated", cities.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public void delete(@PathVariable Long id) {
        cities.delete(id);
    }
}
