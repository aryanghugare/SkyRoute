package com.aryan.skyroute.booking.client;

import com.aryan.skyroute.common.dto.FlightCabinAncillaryResponse;
import com.aryan.skyroute.common.dto.FlightMealResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;

@FeignClient(name = "ancillary-service", fallbackFactory = AncillaryClientFallback.class)
public interface AncillaryClient {

    /** Unknown ids are left out. */
    @GetMapping("/internal/flight-meals")
    List<FlightMealResponse> getMeals(@RequestParam("ids") Collection<Long> ids);

    /** Unknown ids are left out. */
    @GetMapping("/internal/flight-cabin-ancillaries")
    List<FlightCabinAncillaryResponse> getExtras(@RequestParam("ids") Collection<Long> ids);
}
