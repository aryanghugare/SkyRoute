package com.aryan.skyroute.flightops.service;

import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.enums.AirlineStatus;
import com.aryan.skyroute.common.exception.ForbiddenException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.flightops.client.AirlineClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The caller's own airline, looked up from the login and never taken from the request. */
@Component
@RequiredArgsConstructor
public class OwnAirline {

    private final AirlineClient airlines;

    public AirlineResponse of(CurrentUser user) {
        return airlines.getAirlineByOwner(user.id());
    }

    /** For planning flights: an airline that is not approved must not get anything on sale. */
    public AirlineResponse approved(CurrentUser user) {
        AirlineResponse airline = of(user);
        if (airline.status() != AirlineStatus.ACTIVE) {
            throw new ForbiddenException("Your airline is " + airline.status() + "; only approved airlines can do this");
        }
        return airline;
    }
}
