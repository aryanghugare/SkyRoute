package com.aryan.skyroute.seat.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.FlightInstanceResponse;
import com.aryan.skyroute.common.dto.SeatInstanceResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.seat.client.AirlineClient;
import com.aryan.skyroute.seat.client.FlightClient;
import com.aryan.skyroute.seat.dto.CabinAvailability;
import com.aryan.skyroute.seat.service.SeatInstanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/seat-instances")
@RequiredArgsConstructor
public class SeatInstanceController {

    private final SeatInstanceService seats;
    private final AirlineClient airlines;
    private final FlightClient flights;

    /** The seat map a traveler chooses from. */
    @GetMapping("/flight-instance/{flightInstanceId}")
    public ApiResponse<List<SeatInstanceResponse>> list(@PathVariable Long flightInstanceId,
                                                        @RequestParam(required = false) CabinClassType cabinClass) {
        return ApiResponse.ok(seats.list(flightInstanceId, cabinClass));
    }

    @GetMapping("/flight-instance/{flightInstanceId}/cabins")
    public ApiResponse<List<CabinAvailability>> cabins(@PathVariable Long flightInstanceId) {
        return ApiResponse.ok(seats.cabins(flightInstanceId));
    }

    /** Adds missing seats, for departures that were scheduled before the seat map existed. */
    @PostMapping("/flight-instance/{flightInstanceId}/generate")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<Integer> generate(@AuthenticationPrincipal CurrentUser user,
                                         @PathVariable Long flightInstanceId) {
        Long airlineId = airlines.getAirlineByOwner(user.id()).id();
        FlightInstanceResponse departure = flights.getFlightInstance(flightInstanceId);
        if (!departure.airline().id().equals(airlineId)) {
            throw new ResourceNotFoundException("Departure not found with id " + flightInstanceId);
        }
        try {
            int created = seats.createSeats(flightInstanceId, departure.aircraft().id());
            return ApiResponse.ok(created + " seats created", created);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("The seats of this departure are being created right now");
        }
    }

    @PatchMapping("/{id}/blocked")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<SeatInstanceResponse> setBlocked(@AuthenticationPrincipal CurrentUser user,
                                                        @PathVariable Long id, @RequestParam boolean value) {
        Long airlineId = airlines.getAirlineByOwner(user.id()).id();
        return ApiResponse.ok(value ? "Seat blocked" : "Seat released", seats.setBlocked(airlineId, id, value));
    }
}
