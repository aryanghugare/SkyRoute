package com.aryan.skyroute.flightops.service;

import com.aryan.skyroute.common.dto.AircraftResponse;
import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.dto.AirportResponse;
import com.aryan.skyroute.common.dto.FlightInstanceResponse;
import com.aryan.skyroute.common.dto.FlightResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.exception.ServiceUnavailableException;
import com.aryan.skyroute.flightops.client.AirlineClient;
import com.aryan.skyroute.flightops.client.LocationClient;
import com.aryan.skyroute.flightops.client.SeatClient;
import com.aryan.skyroute.flightops.model.Flight;
import com.aryan.skyroute.flightops.model.FlightInstance;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Builds responses. Data of other services is fetched in one batch call per service, not one per row. */
@Component
@RequiredArgsConstructor
public class FlightAssembler {

    private final AirlineClient airlines;
    private final LocationClient locations;
    private final SeatClient seats;

    public FlightResponse toResponse(Flight flight) {
        return toFlights(List.of(flight)).getFirst();
    }

    public List<FlightResponse> toFlights(Collection<Flight> flights) {
        Map<Long, AirportResponse> airports = airports(flights.stream()
                .flatMap(f -> Stream.of(f.getDepartureAirportId(), f.getArrivalAirportId())));
        return flights.stream().map(f -> FlightResponse.builder()
                .id(f.getId())
                .flightNumber(f.getFlightNumber())
                .airlineId(f.getAirlineId())
                .aircraftId(f.getAircraftId())
                .departureAirport(airports.get(f.getDepartureAirportId()))
                .arrivalAirport(airports.get(f.getArrivalAirportId()))
                .active(f.isActive())
                .build()).toList();
    }

    public FlightInstanceResponse toResponse(FlightInstance instance) {
        return toInstances(List.of(instance)).getFirst();
    }

    /** With the free seats of all cabins together. */
    public List<FlightInstanceResponse> toInstances(Collection<FlightInstance> instances) {
        return toInstances(instances, freeSeats(instances, null).orElse(Map.of()));
    }

    /** Empty when seat-service is down: departures are then shown without a seat count. */
    public Optional<Map<Long, Long>> freeSeats(Collection<FlightInstance> instances, CabinClassType cabinClass) {
        if (instances.isEmpty()) {
            return Optional.of(Map.of());
        }
        try {
            return Optional.of(seats.countFree(instances.stream().map(FlightInstance::getId).toList(), cabinClass));
        } catch (ServiceUnavailableException e) {
            return Optional.empty();
        }
    }

    public List<FlightInstanceResponse> toInstances(Collection<FlightInstance> instances, Map<Long, Long> freeSeats) {
        Map<Long, AirportResponse> airports = airports(instances.stream()
                .flatMap(i -> Stream.of(i.getDepartureAirportId(), i.getArrivalAirportId())));
        Map<Long, AirlineResponse> airlineById = load(
                instances.stream().map(FlightInstance::getAirlineId), airlines::getAirlines, AirlineResponse::id);
        Map<Long, AircraftResponse> aircraftById = load(
                instances.stream().map(FlightInstance::getAircraftId), airlines::getAircraft, AircraftResponse::id);
        return instances.stream().map(i -> FlightInstanceResponse.builder()
                .id(i.getId())
                .flightId(i.getFlight().getId())
                .flightNumber(i.getFlight().getFlightNumber())
                .airline(airlineById.get(i.getAirlineId()))
                .aircraft(aircraftById.get(i.getAircraftId()))
                .departureAirport(airports.get(i.getDepartureAirportId()))
                .arrivalAirport(airports.get(i.getArrivalAirportId()))
                .departureTime(i.getDepartureTime())
                .arrivalTime(i.getArrivalTime())
                .durationMinutes(i.getDurationMinutes())
                .totalSeats(i.getTotalSeats())
                .availableSeats(freeSeats.containsKey(i.getId()) ? freeSeats.get(i.getId()).intValue() : null)
                .terminal(i.getTerminal())
                .gate(i.getGate())
                .status(i.getStatus())
                .build()).toList();
    }

    private Map<Long, AirportResponse> airports(Stream<Long> ids) {
        return load(ids, locations::getAirports, AirportResponse::id);
    }

    private static <T> Map<Long, T> load(Stream<Long> ids, Function<Collection<Long>, List<T>> call,
                                         Function<T, Long> id) {
        Set<Long> distinct = ids.collect(Collectors.toSet());
        return distinct.isEmpty() ? Map.of()
                : call.apply(distinct).stream().collect(Collectors.toMap(id, Function.identity()));
    }
}
