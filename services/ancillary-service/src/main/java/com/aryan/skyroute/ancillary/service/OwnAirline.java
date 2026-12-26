package com.aryan.skyroute.ancillary.service;

import com.aryan.skyroute.ancillary.client.AirlineClient;
import com.aryan.skyroute.ancillary.client.FlightClient;
import com.aryan.skyroute.common.dto.FlightResponse;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The caller's own airline and flights, looked up from the login and never taken from the request. */
@Component
@RequiredArgsConstructor
public class OwnAirline {

    private final AirlineClient airlines;
    private final FlightClient flights;

    public Long id(CurrentUser user) {
        return airlines.getAirlineByOwner(user.id()).id();
    }

    /** Another airline's flight looks like it does not exist. */
    public FlightResponse flight(Long airlineId, Long flightId) {
        FlightResponse flight = flights.getFlight(flightId);
        if (!flight.airlineId().equals(airlineId)) {
            throw new ResourceNotFoundException("Flight not found with id " + flightId);
        }
        return flight;
    }
}
