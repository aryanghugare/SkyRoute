package com.aryan.skyroute.flightops.client;

import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;

@FeignClient(name = "pricing-service", fallbackFactory = PricingClientFallback.class)
public interface PricingClient {

    /** The cheapest fare of each flight in one cabin. Flights without a fare are left out. */
    @GetMapping("/internal/fares/lowest")
    List<FareResponse> getLowestFares(@RequestParam("flightIds") Collection<Long> flightIds,
                                      @RequestParam("cabinClass") CabinClassType cabinClass);
}
