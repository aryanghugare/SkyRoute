package com.aryan.skyroute.flightops.repository;

import com.aryan.skyroute.common.enums.FlightStatus;
import com.aryan.skyroute.flightops.dto.FlightSearchRequest;
import com.aryan.skyroute.flightops.model.FlightInstance;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The part of a search the database can answer. */
public final class FlightSearchSpecification {

    private static final Set<FlightStatus> ON_SALE = EnumSet.of(FlightStatus.SCHEDULED, FlightStatus.DELAYED);

    private FlightSearchSpecification() {
    }

    public static Specification<FlightInstance> of(FlightSearchRequest request, Set<Long> airlineIds, Instant now) {
        return (instance, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            all.add(cb.equal(instance.get("departureAirportId"), request.departureAirportId()));
            all.add(cb.equal(instance.get("arrivalAirportId"), request.arrivalAirportId()));
            all.add(cb.greaterThanOrEqualTo(instance.get("departureTime"), request.date().atStartOfDay()));
            all.add(cb.lessThan(instance.get("departureTime"), request.date().plusDays(1).atStartOfDay()));
            all.add(cb.greaterThan(instance.get("departureAt"), now));
            all.add(instance.get("status").in(ON_SALE));
            all.add(cb.isTrue(instance.get("flight").get("active")));
            all.add(instance.get("airlineId").in(airlineIds));
            all.add(cb.greaterThanOrEqualTo(instance.get("totalSeats"), request.passengers()));
            if (request.departureWindow() != null) {
                all.add(request.departureWindow().contains(cb, instance.get("departureTime")));
            }
            if (request.arrivalWindow() != null) {
                all.add(request.arrivalWindow().contains(cb, instance.get("arrivalTime")));
            }
            if (request.maxDurationMinutes() != null) {
                all.add(cb.lessThanOrEqualTo(instance.get("durationMinutes"), request.maxDurationMinutes()));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
    }
}
