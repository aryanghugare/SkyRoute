package com.aryan.skyroute.booking.client;

import com.aryan.skyroute.common.dto.SeatInstanceResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;

@FeignClient(name = "seat-service", fallbackFactory = SeatClientFallback.class)
public interface SeatClient {

    /** Unknown ids are left out. */
    @GetMapping("/internal/seat-instances")
    List<SeatInstanceResponse> getSeats(@RequestParam("ids") Collection<Long> ids);
}
