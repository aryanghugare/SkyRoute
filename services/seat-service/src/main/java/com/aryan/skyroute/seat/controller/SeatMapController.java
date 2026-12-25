package com.aryan.skyroute.seat.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.seat.dto.SeatMapRequest;
import com.aryan.skyroute.seat.dto.SeatMapResponse;
import com.aryan.skyroute.seat.dto.SeatResponse;
import com.aryan.skyroute.seat.dto.SeatUpdateRequest;
import com.aryan.skyroute.seat.service.SeatMapService;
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

@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('AIRLINE_OWNER')")
@RequiredArgsConstructor
public class SeatMapController {

    private final SeatMapService seatMaps;

    @GetMapping("/seat-maps/{id}")
    public ApiResponse<SeatMapResponse> get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(seatMaps.getOwn(user, id));
    }

    @GetMapping("/seat-maps/cabin-class/{cabinClassId}")
    public ApiResponse<SeatMapResponse> getByCabin(@AuthenticationPrincipal CurrentUser user,
                                                   @PathVariable Long cabinClassId) {
        return ApiResponse.ok(seatMaps.getOwnByCabin(user, cabinClassId));
    }

    @PostMapping("/seat-maps")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SeatMapResponse> create(@AuthenticationPrincipal CurrentUser user,
                                               @Valid @RequestBody SeatMapRequest request) {
        return ApiResponse.ok("Seat map created", seatMaps.create(user, request));
    }

    @PutMapping("/seat-maps/{id}")
    public ApiResponse<SeatMapResponse> replace(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                                @Valid @RequestBody SeatMapRequest request) {
        return ApiResponse.ok("Seat map replaced", seatMaps.replace(user, id, request));
    }

    @DeleteMapping("/seat-maps/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        seatMaps.delete(user, id);
    }

    @PutMapping("/seats/{id}")
    public ApiResponse<SeatResponse> updateSeat(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                                @Valid @RequestBody SeatUpdateRequest request) {
        return ApiResponse.ok("Seat updated", seatMaps.updateSeat(user, id, request));
    }
}
