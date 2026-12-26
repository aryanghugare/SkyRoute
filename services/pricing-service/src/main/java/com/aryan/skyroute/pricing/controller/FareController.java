package com.aryan.skyroute.pricing.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.pricing.dto.FareRequest;
import com.aryan.skyroute.pricing.service.FareService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Anyone logged in can read fares; airlines manage their own. */
@RestController
@RequestMapping("/api/fares")
@RequiredArgsConstructor
public class FareController {

    private final FareService fares;

    @GetMapping("/{id}")
    public ApiResponse<FareResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(fares.get(id));
    }

    /** The fares a traveler can choose from; cabinClass is optional. */
    @GetMapping("/flight/{flightId}")
    public ApiResponse<List<FareResponse>> listByFlight(@PathVariable Long flightId,
                                                        @RequestParam(required = false) CabinClassType cabinClass) {
        return ApiResponse.ok(fares.listByFlight(flightId, cabinClass));
    }

    /** All fares of the caller's airline. */
    @GetMapping
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<List<FareResponse>> list(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(fares.listOwn(user));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FareResponse> create(@AuthenticationPrincipal CurrentUser user,
                                            @Valid @RequestBody FareRequest request) {
        return ApiResponse.ok("Fare created", fares.create(user, request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FareResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                            @Valid @RequestBody FareRequest request) {
        return ApiResponse.ok("Fare updated", fares.update(user, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        fares.delete(user, id);
    }
}
