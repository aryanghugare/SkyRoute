package com.aryan.skyroute.seat.controller;

import com.aryan.skyroute.common.dto.SeatHoldRequest;
import com.aryan.skyroute.common.dto.SeatInstanceResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.seat.service.SeatInstanceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** For other services through Feign; the gateway has no route here. */
@RestController
@RequestMapping("/internal/seat-instances")
@RequiredArgsConstructor
public class InternalSeatInstanceController {

    private final SeatInstanceService seats;

    @GetMapping
    public List<SeatInstanceResponse> getAll(@RequestParam @Size(max = 50) Set<Long> ids) {
        return seats.getAll(ids);
    }

    /**
     * 409 with the seat number if somebody else holds or has one of the seats. Answers false when the
     * holds are not available right now.
     */
    @PostMapping("/hold")
    public boolean hold(@Valid @RequestBody SeatHoldRequest request) {
        return seats.hold(request);
    }

    @DeleteMapping("/hold")
    public void release(@RequestParam @Size(max = 20) String holder, @RequestParam @Size(max = 50) Set<Long> ids) {
        seats.release(holder, ids);
    }

    /** Departure id to number of free seats; cabinClass is optional. */
    @GetMapping("/free")
    public Map<Long, Long> free(@RequestParam @Size(max = 400) Set<Long> flightInstanceIds,
                                @RequestParam(required = false) CabinClassType cabinClass) {
        return seats.countFree(flightInstanceIds, cabinClass);
    }

    @GetMapping("/with-bookings")
    public Set<Long> withBookings(@RequestParam @Size(max = 400) Set<Long> flightInstanceIds) {
        return seats.findWithBookings(flightInstanceIds);
    }
}
