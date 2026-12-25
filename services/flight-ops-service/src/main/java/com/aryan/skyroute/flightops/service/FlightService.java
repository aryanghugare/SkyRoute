package com.aryan.skyroute.flightops.service;

import com.aryan.skyroute.common.dto.AircraftResponse;
import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.dto.FlightResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.flightops.client.AirlineClient;
import com.aryan.skyroute.flightops.client.LocationClient;
import com.aryan.skyroute.flightops.dto.FlightRequest;
import com.aryan.skyroute.flightops.model.Flight;
import com.aryan.skyroute.flightops.repository.FlightInstanceRepository;
import com.aryan.skyroute.flightops.repository.FlightRepository;
import com.aryan.skyroute.flightops.repository.FlightScheduleRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/** Calls to other services happen before a transaction starts, so no database connection waits for them. */
@Service
@RequiredArgsConstructor
public class FlightService {

    private final FlightRepository flights;
    private final FlightScheduleRepository schedules;
    private final FlightInstanceRepository instances;
    private final AirlineClient airlines;
    private final LocationClient locations;
    private final OwnAirline ownAirline;
    private final FlightAssembler assembler;

    public FlightResponse get(Long id) {
        return assembler.toResponse(flights.findById(id).orElseThrow(() -> notFound(id)));
    }

    public PageResponse<FlightResponse> listOwn(CurrentUser user, Long departureAirportId, Long arrivalAirportId,
                                                int page, int size) {
        Long airlineId = ownAirline.of(user).id();
        Specification<Flight> spec = (flight, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            all.add(cb.equal(flight.get("airlineId"), airlineId));
            if (departureAirportId != null) {
                all.add(cb.equal(flight.get("departureAirportId"), departureAirportId));
            }
            if (arrivalAirportId != null) {
                all.add(cb.equal(flight.get("arrivalAirportId"), arrivalAirportId));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
        Page<Flight> result = flights.findAll(spec, PageRequest.of(page, size, Sort.by("flightNumber")));
        return new PageResponse<>(assembler.toFlights(result.getContent()), page, size,
                result.getTotalElements(), result.getTotalPages());
    }

    public FlightResponse create(CurrentUser user, FlightRequest request) {
        AirlineResponse airline = ownAirline.approved(user);
        validate(airline, request);
        if (flights.existsByFlightNumber(request.flightNumber())) {
            throw duplicate(request);
        }
        Flight flight = new Flight();
        flight.setAirlineId(airline.id());
        return assembler.toResponse(save(flight, request));
    }

    public FlightResponse update(CurrentUser user, Long id, FlightRequest request) {
        AirlineResponse airline = ownAirline.approved(user);
        Flight flight = findOwn(airline, id);
        validate(airline, request);
        if (flights.existsByFlightNumberAndIdNot(request.flightNumber(), id)) {
            throw duplicate(request);
        }
        boolean sameRoute = flight.getDepartureAirportId().equals(request.departureAirportId())
                && flight.getArrivalAirportId().equals(request.arrivalAirportId());
        if (!sameRoute && instances.existsByFlightId(id)) {
            throw new ConflictException("This flight already has departures, so its route cannot change. "
                    + "Create a new flight instead.");
        }
        return assembler.toResponse(save(flight, request));
    }

    public FlightResponse setActive(CurrentUser user, Long id, boolean active) {
        Flight flight = findOwn(ownAirline.approved(user), id);
        flight.setActive(active);
        return assembler.toResponse(flights.save(flight));
    }

    public void delete(CurrentUser user, Long id) {
        Flight flight = findOwn(ownAirline.of(user), id);
        if (schedules.existsByFlightId(id) || instances.existsByFlightId(id)) {
            throw hasDepartures();
        }
        try {
            flights.delete(flight);
        } catch (DataIntegrityViolationException e) {
            // A schedule was added in between: the foreign key decides.
            throw hasDepartures();
        }
    }

    /** Someone else's flight looks like it does not exist. */
    Flight findOwn(AirlineResponse airline, Long id) {
        return flights.findById(id)
                .filter(f -> f.getAirlineId().equals(airline.id()))
                .orElseThrow(() -> notFound(id));
    }

    private void validate(AirlineResponse airline, FlightRequest request) {
        if (!request.flightNumber().startsWith(airline.iataCode())) {
            throw new BadRequestException("Flight numbers of " + airline.name() + " start with " + airline.iataCode());
        }
        if (request.departureAirportId().equals(request.arrivalAirportId())) {
            throw new BadRequestException("Departure and arrival airport must be different");
        }
        AircraftResponse aircraft = airlines.getAircraft(request.aircraftId());
        if (!aircraft.airlineId().equals(airline.id())) {
            throw new ResourceNotFoundException("Aircraft not found with id " + request.aircraftId());
        }
        if (locations.getAirports(List.of(request.departureAirportId(), request.arrivalAirportId())).size() < 2) {
            throw new BadRequestException("Unknown departure or arrival airport");
        }
    }

    private Flight save(Flight flight, FlightRequest request) {
        flight.setFlightNumber(request.flightNumber());
        flight.setAircraftId(request.aircraftId());
        flight.setDepartureAirportId(request.departureAirportId());
        flight.setArrivalAirportId(request.arrivalAirportId());
        try {
            return flights.save(flight);
        } catch (DataIntegrityViolationException e) {
            throw duplicate(request);
        }
    }

    private static ConflictException hasDepartures() {
        return new ConflictException("This flight has schedules or departures. Deactivate it instead.");
    }

    private static ConflictException duplicate(FlightRequest request) {
        return new ConflictException("Flight " + request.flightNumber() + " already exists");
    }

    private static ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Flight not found with id " + id);
    }
}
