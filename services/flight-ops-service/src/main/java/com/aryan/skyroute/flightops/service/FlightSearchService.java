package com.aryan.skyroute.flightops.service;

import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.dto.FlightInstanceResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.exception.ServiceUnavailableException;
import com.aryan.skyroute.flightops.client.AirlineClient;
import com.aryan.skyroute.flightops.client.PricingClient;
import com.aryan.skyroute.flightops.dto.FlightSearchRequest;
import com.aryan.skyroute.flightops.model.FlightInstance;
import com.aryan.skyroute.flightops.repository.FlightInstanceRepository;
import com.aryan.skyroute.flightops.repository.FlightSearchSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Finds departures for one route and day.
 *
 * <p>Prices live in pricing-service, so price filter, price sorting and paging happen here, on all
 * matches of that route and day (a small number). Paging in the database first would give wrong
 * totals and pages with gaps.
 */
@Service
@RequiredArgsConstructor
public class FlightSearchService {

    private final FlightInstanceRepository instances;
    private final AirlineClient airlines;
    private final PricingClient pricing;
    private final FlightAssembler assembler;

    public PageResponse<FlightInstanceResponse> search(FlightSearchRequest request) {
        List<FlightInstance> matches = findOnSale(request);
        // A departure that is missing here has no seats in this cabin. If seat-service is down, all
        // matches are shown; the booking checks the seats again anyway.
        Optional<Map<Long, Long>> free = assembler.freeSeats(matches, request.cabinClass());
        if (free.isPresent()) {
            Map<Long, Long> seats = free.get();
            matches = matches.stream()
                    .filter(i -> seats.getOrDefault(i.getId(), 0L) >= request.passengers()).toList();
        }
        Map<Long, FareResponse> fares = Map.of();
        if (!matches.isEmpty()) {
            Optional<Map<Long, FareResponse>> found = lowestFares(matches, request);
            if (found.isPresent()) {
                fares = found.get();
                matches = keepAffordable(matches, fares, request);
            }
        }
        matches = matches.stream().sorted(order(request, fares)).toList();

        List<FlightInstance> page = matches.stream()
                .skip((long) request.page() * request.size()).limit(request.size()).toList();
        Map<Long, FareResponse> fareByFlight = fares;
        List<FlightInstanceResponse> content = assembler.toInstances(page, free.orElse(Map.of())).stream()
                .map(i -> i.toBuilder().lowestFare(fareByFlight.get(i.flightId())).build()).toList();
        int totalPages = Math.ceilDiv(matches.size(), request.size());
        return new PageResponse<>(content, request.page(), request.size(), matches.size(), totalPages);
    }

    private List<FlightInstance> findOnSale(FlightSearchRequest request) {
        // Also leaves out suspended and banned airlines.
        Set<Long> airlineIds = new HashSet<>(airlines.getActiveAirlineIds(request.alliance()));
        if (!request.airlineIds().isEmpty()) {
            airlineIds.retainAll(request.airlineIds());
        }
        return airlineIds.isEmpty() ? List.of()
                : instances.findAll(FlightSearchSpecification.of(request, airlineIds, Instant.now()));
    }

    /** Empty when pricing-service is down: flights are then shown without prices. */
    private Optional<Map<Long, FareResponse>> lowestFares(List<FlightInstance> matches, FlightSearchRequest request) {
        Set<Long> flightIds = matches.stream().map(i -> i.getFlight().getId()).collect(Collectors.toSet());
        try {
            return Optional.of(pricing.getLowestFares(flightIds, request.cabinClass()).stream()
                    .collect(Collectors.toMap(FareResponse::flightId, Function.identity())));
        } catch (ServiceUnavailableException e) {
            if (request.hasPriceFilter()) {
                // Ignoring the filter would show flights above the traveler's limit.
                throw e;
            }
            return Optional.empty();
        }
    }

    /** A flight without a fare in this cabin cannot be booked, so it is left out. */
    private static List<FlightInstance> keepAffordable(List<FlightInstance> matches, Map<Long, FareResponse> fares,
                                                       FlightSearchRequest request) {
        return matches.stream().filter(i -> {
            FareResponse fare = fares.get(i.getFlight().getId());
            return fare != null
                    && (request.minPrice() == null || fare.totalPrice().compareTo(request.minPrice()) >= 0)
                    && (request.maxPrice() == null || fare.totalPrice().compareTo(request.maxPrice()) <= 0);
        }).toList();
    }

    private static Comparator<FlightInstance> order(FlightSearchRequest request, Map<Long, FareResponse> fares) {
        Comparator<FlightInstance> order = switch (request.sortBy()) {
            case DEPARTURE -> Comparator.comparing(FlightInstance::getDepartureAt);
            case ARRIVAL -> Comparator.comparing(FlightInstance::getArrivalAt);
            case DURATION -> Comparator.comparing(FlightInstance::getDurationMinutes);
            // Without prices (pricing-service down) all are equal and departure time decides.
            case PRICE -> Comparator.comparing(i -> fares.isEmpty() ? BigDecimal.ZERO
                    : fares.get(i.getFlight().getId()).totalPrice());
        };
        return (request.descending() ? order.reversed() : order)
                .thenComparing(FlightInstance::getDepartureAt).thenComparing(FlightInstance::getId);
    }
}
