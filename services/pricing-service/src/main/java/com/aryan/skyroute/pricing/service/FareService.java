package com.aryan.skyroute.pricing.service;

import com.aryan.skyroute.common.dto.CabinClassResponse;
import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.dto.FlightResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.pricing.client.AirlineClient;
import com.aryan.skyroute.pricing.client.FlightClient;
import com.aryan.skyroute.pricing.client.SeatClient;
import com.aryan.skyroute.pricing.dto.FareRequest;
import com.aryan.skyroute.pricing.model.Fare;
import com.aryan.skyroute.pricing.repository.FareRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Calls to other services happen before a transaction starts, so no database connection waits for them. */
@Service
@RequiredArgsConstructor
public class FareService {

    private static final Comparator<Fare> CHEAPEST_FIRST =
            Comparator.comparing(Fare::getTotalPrice).thenComparing(Fare::getId);

    private final FareRepository fares;
    private final AirlineClient airlines;
    private final FlightClient flights;
    private final SeatClient seats;

    public FareResponse get(Long id) {
        return FareMapper.toResponse(fares.findById(id).orElseThrow(() -> notFound(id)));
    }

    /** What a traveler can choose from, cheapest first. cabinClass is optional. */
    public List<FareResponse> listByFlight(Long flightId, CabinClassType cabinClass) {
        return fares.findByFlightId(flightId).stream()
                .filter(f -> cabinClass == null || f.getCabinClass() == cabinClass)
                .sorted(Comparator.comparing(Fare::getCabinClass).thenComparing(CHEAPEST_FIRST))
                .map(FareMapper::toResponse).toList();
    }

    public List<FareResponse> listOwn(CurrentUser user) {
        return fares.findByAirlineId(airlineId(user)).stream()
                .sorted(Comparator.comparing(Fare::getFlightId).thenComparing(Fare::getCabinClass)
                        .thenComparing(CHEAPEST_FIRST))
                .map(FareMapper::toResponse).toList();
    }

    /** One fare per flight. Flights without a fare in this cabin are left out. */
    public List<FareResponse> findLowest(Collection<Long> flightIds, CabinClassType cabinClass) {
        return fares.findByFlightIdInAndCabinClass(flightIds, cabinClass).stream()
                .collect(Collectors.toMap(Fare::getFlightId, Function.identity(),
                        (a, b) -> CHEAPEST_FIRST.compare(a, b) <= 0 ? a : b))
                .values().stream().map(FareMapper::toResponse).toList();
    }

    public FareResponse create(CurrentUser user, FareRequest request) {
        Long airlineId = airlineId(user);
        FlightResponse flight = flights.getFlight(request.flightId());
        if (!flight.airlineId().equals(airlineId)) {
            throw new ResourceNotFoundException("Flight not found with id " + request.flightId());
        }
        CabinClassResponse cabin = seats.getCabinClass(request.cabinClassId());
        if (!cabin.aircraftId().equals(flight.aircraftId())) {
            throw new BadRequestException("This cabin is not on the aircraft of flight " + flight.flightNumber());
        }
        if (fares.existsByFlightIdAndCabinClassAndNameIgnoreCase(flight.id(), cabin.type(), request.name())) {
            throw duplicate(request, cabin.type());
        }
        Fare fare = new Fare();
        fare.setAirlineId(airlineId);
        fare.setFlightId(flight.id());
        fare.setCabinClassId(cabin.id());
        fare.setCabinClass(cabin.type());
        return save(fare, request);
    }

    /** Bookings keep the price they were made with. */
    public FareResponse update(CurrentUser user, Long id, FareRequest request) {
        Fare fare = findOwn(user, id);
        if (!fare.getFlightId().equals(request.flightId()) || !fare.getCabinClassId().equals(request.cabinClassId())) {
            throw new BadRequestException("Flight and cabin of a fare cannot change; create a new fare instead");
        }
        if (fares.existsByFlightIdAndCabinClassAndNameIgnoreCaseAndIdNot(
                fare.getFlightId(), fare.getCabinClass(), request.name(), id)) {
            throw duplicate(request, fare.getCabinClass());
        }
        return save(fare, request);
    }

    /** Deletes its rules and baggage policy too. */
    public void delete(CurrentUser user, Long id) {
        fares.delete(findOwn(user, id));
    }

    Long airlineId(CurrentUser user) {
        return airlines.getAirlineByOwner(user.id()).id();
    }

    /** Another airline's fare looks like it does not exist. */
    Fare findOwn(CurrentUser user, Long id) {
        Long airlineId = airlineId(user);
        return fares.findById(id).filter(f -> f.getAirlineId().equals(airlineId)).orElseThrow(() -> notFound(id));
    }

    private FareResponse save(Fare fare, FareRequest request) {
        fare.setName(request.name());
        fare.setType(request.type());
        fare.setBaseFare(request.baseFare());
        fare.setTaxesAndFees(request.taxesAndFees());
        fare.setAirlineFees(request.airlineFees());
        fare.setBenefits(request.benefits());
        try {
            return FareMapper.toResponse(fares.save(fare));
        } catch (DataIntegrityViolationException e) {
            throw duplicate(request, fare.getCabinClass());
        }
    }

    private static ConflictException duplicate(FareRequest request, CabinClassType cabin) {
        return new ConflictException("This flight already has a fare named " + request.name() + " in " + cabin);
    }

    private static ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Fare not found with id " + id);
    }
}
