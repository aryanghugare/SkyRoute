package com.aryan.skyroute.ancillary.client;

import com.aryan.skyroute.common.dto.CabinClassResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "seat-service", fallbackFactory = SeatClientFallback.class)
public interface SeatClient {

    @GetMapping("/internal/cabin-classes/{id}")
    CabinClassResponse getCabinClass(@PathVariable("id") Long id);
}
