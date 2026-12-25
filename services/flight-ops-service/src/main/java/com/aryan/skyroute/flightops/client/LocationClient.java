package com.aryan.skyroute.flightops.client;

import com.aryan.skyroute.common.dto.AirportResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;

@FeignClient(name = "location-service", fallbackFactory = LocationClientFallback.class)
public interface LocationClient {

    @GetMapping("/internal/airports")
    List<AirportResponse> getAirports(@RequestParam("ids") Collection<Long> ids);
}
