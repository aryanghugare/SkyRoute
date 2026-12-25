package com.aryan.skyroute.flightops.client;

import com.aryan.skyroute.common.enums.CabinClassType;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

@FeignClient(name = "seat-service", fallbackFactory = SeatClientFallback.class)
public interface SeatClient {

    /** Departure id to number of free seats. Departures without seats (in that cabin) are left out. */
    @GetMapping("/internal/seat-instances/free")
    Map<Long, Long> countFree(@RequestParam("flightInstanceIds") Collection<Long> flightInstanceIds,
                              @RequestParam(name = "cabinClass", required = false) CabinClassType cabinClass);

    /** Those of the departures that have at least one held or booked seat. */
    @GetMapping("/internal/seat-instances/with-bookings")
    Set<Long> findWithBookings(@RequestParam("flightInstanceIds") Collection<Long> flightInstanceIds);
}
