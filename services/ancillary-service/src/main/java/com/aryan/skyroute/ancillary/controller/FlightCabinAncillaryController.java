package com.aryan.skyroute.ancillary.controller;

import com.aryan.skyroute.ancillary.dto.FlightCabinAncillaryRequest;
import com.aryan.skyroute.ancillary.service.FlightCabinAncillaryService;
import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.FlightCabinAncillaryResponse;
import com.aryan.skyroute.common.enums.AncillaryType;
import com.aryan.skyroute.common.enums.CabinClassType;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Extras offered in a cabin of a flight. Anyone logged in can see them; airlines manage their own. */
@RestController
@RequestMapping("/api/flight-cabin-ancillaries")
@RequiredArgsConstructor
public class FlightCabinAncillaryController {

    private final FlightCabinAncillaryService offers;

    /** What travelers can add on this flight; cabinClass and type are optional. */
    @GetMapping("/flight/{flightId}")
    public ApiResponse<List<FlightCabinAncillaryResponse>> listOnSale(
            @PathVariable Long flightId,
            @RequestParam(required = false) CabinClassType cabinClass,
            @RequestParam(required = false) AncillaryType type) {
        return ApiResponse.ok(offers.listOnSale(flightId, cabinClass, type));
    }

    /** For the airline: also those that are not on sale. */
    @GetMapping("/flight/{flightId}/all")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<List<FlightCabinAncillaryResponse>> listOwn(@AuthenticationPrincipal CurrentUser user,
                                                                   @PathVariable Long flightId) {
        return ApiResponse.ok(offers.listOwn(user, flightId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FlightCabinAncillaryResponse> create(@AuthenticationPrincipal CurrentUser user,
                                      @Valid @RequestBody FlightCabinAncillaryRequest request) {
        return ApiResponse.ok("Extra added", offers.create(user, request));
    }

    /** All of them or none. */
    @PostMapping("/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<List<FlightCabinAncillaryResponse>> createAll(
            @AuthenticationPrincipal CurrentUser user,
            @RequestBody @Size(min = 1, max = 50) List<@Valid FlightCabinAncillaryRequest> requests) {
        return ApiResponse.ok(offers.createAll(user, requests));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<FlightCabinAncillaryResponse> update(
            @AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
            @Valid @RequestBody FlightCabinAncillaryRequest request) {
        return ApiResponse.ok("Extra updated", offers.update(user, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        offers.delete(user, id);
    }
}
