package com.aryan.skyroute.booking.client;

import com.aryan.skyroute.common.dto.SeatHoldRequest;
import com.aryan.skyroute.common.dto.SeatInstanceResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;

@FeignClient(name = "seat-service", fallbackFactory = SeatClientFallback.class)
public interface SeatClient {

    /** Unknown ids are left out. */
    @GetMapping("/internal/seat-instances")
    List<SeatInstanceResponse> getSeats(@RequestParam("ids") Collection<Long> ids);

    /**
     * Keeps the seats for one booking. 409 if somebody else holds or has one of them; false if the holds
     * are not available right now.
     */
    @PostMapping("/internal/seat-instances/hold")
    boolean hold(@RequestBody SeatHoldRequest request);

    /** Frees what the holder still has. */
    @DeleteMapping("/internal/seat-instances/hold")
    void release(@RequestParam("holder") String holder, @RequestParam("ids") Collection<Long> ids);
}
