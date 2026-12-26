package com.aryan.skyroute.ancillary.controller;

import com.aryan.skyroute.ancillary.dto.FlightMealRequest;
import com.aryan.skyroute.ancillary.service.FlightMealService;
import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.FlightMealResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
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

/** Meals offered on a flight. Anyone logged in can see them; airlines manage their own. */
@RestController
@RequestMapping("/api/flight-meals")
@RequiredArgsConstructor
public class FlightMealController {

    private final FlightMealService flightMeals;

    /** What travelers can order on this flight. */
    @GetMapping("/flight/{flightId}")
    public ApiResponse<List<FlightMealResponse>> listOnSale(@PathVariable Long flightId) {
        return ApiResponse.ok(flightMeals.listOnSale(flightId));
    }

    /** For the airline: also those that are not on sale. */
    @GetMapping("/flight/{flightId}/all")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<List<FlightMealResponse>> listOwn(@AuthenticationPrincipal CurrentUser user,
                                            @PathVariable Long flightId) {
        return ApiResponse.ok(flightMeals.listOwn(user, flightId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FlightMealResponse> create(@AuthenticationPrincipal CurrentUser user,
                                      @Valid @RequestBody FlightMealRequest request) {
        return ApiResponse.ok("Meal added", flightMeals.create(user, request));
    }

    /** All of them or none. */
    @PostMapping("/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<List<FlightMealResponse>> createAll(
            @AuthenticationPrincipal CurrentUser user,
            @RequestBody @Size(min = 1, max = 50) List<@Valid FlightMealRequest> requests) {
        return ApiResponse.ok(flightMeals.createAll(user, requests));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FlightMealResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                      @Valid @RequestBody FlightMealRequest request) {
        return ApiResponse.ok("Meal updated", flightMeals.update(user, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        flightMeals.delete(user, id);
    }
}
