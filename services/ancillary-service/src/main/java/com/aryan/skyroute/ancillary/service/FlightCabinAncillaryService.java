package com.aryan.skyroute.ancillary.service;

import com.aryan.skyroute.ancillary.client.SeatClient;
import com.aryan.skyroute.ancillary.dto.FlightCabinAncillaryRequest;
import com.aryan.skyroute.ancillary.model.Ancillary;
import com.aryan.skyroute.ancillary.model.FlightCabinAncillary;
import com.aryan.skyroute.ancillary.repository.FlightCabinAncillaryRepository;
import com.aryan.skyroute.common.dto.CabinClassResponse;
import com.aryan.skyroute.common.dto.FlightCabinAncillaryResponse;
import com.aryan.skyroute.common.dto.FlightResponse;
import com.aryan.skyroute.common.dto.InsuranceCoverageResponse;
import com.aryan.skyroute.common.enums.AncillaryType;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Calls to other services happen before a transaction starts, so no database connection waits for them. */
@Service
@RequiredArgsConstructor
public class FlightCabinAncillaryService {

    private final FlightCabinAncillaryRepository offers;
    private final AncillaryService ancillaries;
    private final InsuranceCoverageService coverages;
    private final OwnAirline ownAirline;
    private final SeatClient seats;

    /** What a traveler can add on this flight; cabinClass and type are optional. */
    public List<FlightCabinAncillaryResponse> listOnSale(Long flightId, CabinClassType cabinClass, AncillaryType type) {
        return toResponses(offers.findByFlightId(flightId).stream()
                .filter(FlightCabinAncillary::isAvailable)
                .filter(o -> cabinClass == null || o.getCabinClass() == cabinClass)
                .filter(o -> type == null || o.getAncillary().getType() == type).toList());
    }

    /** Also those that are not on sale. */
    public List<FlightCabinAncillaryResponse> listOwn(CurrentUser user, Long flightId) {
        ownAirline.flight(ownAirline.id(user), flightId);
        return toResponses(offers.findByFlightId(flightId));
    }

    /** For other services. Unknown ids are left out. */
    public List<FlightCabinAncillaryResponse> getAll(Collection<Long> ids) {
        return toResponses(offers.findByIdIn(ids));
    }

    public FlightCabinAncillaryResponse create(CurrentUser user, FlightCabinAncillaryRequest request) {
        return createAll(user, List.of(request)).getFirst();
    }

    /** All of them or none: saveAll is one transaction. */
    public List<FlightCabinAncillaryResponse> createAll(CurrentUser user, List<FlightCabinAncillaryRequest> requests) {
        Long airlineId = ownAirline.id(user);
        Map<Long, FlightResponse> flights = requests.stream().map(FlightCabinAncillaryRequest::flightId).distinct()
                .collect(Collectors.toMap(Function.identity(), id -> ownAirline.flight(airlineId, id)));
        Map<Long, CabinClassResponse> cabins = requests.stream().map(FlightCabinAncillaryRequest::cabinClassId)
                .distinct().collect(Collectors.toMap(Function.identity(), seats::getCabinClass));
        List<FlightCabinAncillary> created = requests.stream().map(request -> {
            FlightResponse flight = flights.get(request.flightId());
            CabinClassResponse cabin = cabins.get(request.cabinClassId());
            if (!cabin.aircraftId().equals(flight.aircraftId())) {
                throw new BadRequestException("This cabin is not on the aircraft of flight " + flight.flightNumber());
            }
            FlightCabinAncillary offer = new FlightCabinAncillary();
            offer.setFlightId(flight.id());
            offer.setCabinClass(cabin.type());
            offer.setAncillary(ancillaries.findOwn(airlineId, request.ancillaryId()));
            return apply(offer, request);
        }).toList();
        try {
            offers.saveAll(created);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("This cabin already offers "
                    + (created.size() == 1 ? created.getFirst().getAncillary().getName() : "one of these extras"));
        }
        return toResponses(created);
    }

    /** Price, quantity and availability; bookings keep the price they were made with. */
    public FlightCabinAncillaryResponse update(CurrentUser user, Long id, FlightCabinAncillaryRequest request) {
        FlightCabinAncillary offer = findOwn(user, id);
        if (!offer.getFlightId().equals(request.flightId())
                || !offer.getAncillary().getId().equals(request.ancillaryId())
                || offer.getCabinClass() != seats.getCabinClass(request.cabinClassId()).type()) {
            throw new BadRequestException("Flight, cabin and extra cannot change; add the other extra instead");
        }
        offers.save(apply(offer, request));
        return toResponses(List.of(offer)).getFirst();
    }

    public void delete(CurrentUser user, Long id) {
        offers.delete(findOwn(user, id));
    }

    private FlightCabinAncillary findOwn(CurrentUser user, Long id) {
        Long airlineId = ownAirline.id(user);
        return offers.findById(id).filter(o -> o.getAncillary().getAirlineId().equals(airlineId))
                .orElseThrow(() -> new ResourceNotFoundException("Flight extra not found with id " + id));
    }

    private static FlightCabinAncillary apply(FlightCabinAncillary offer, FlightCabinAncillaryRequest request) {
        offer.setPrice(request.price());
        offer.setMaxQuantity(request.maxQuantity());
        offer.setIncludedInFare(request.includedInFare());
        offer.setAvailable(request.available());
        return offer;
    }

    private List<FlightCabinAncillaryResponse> toResponses(List<FlightCabinAncillary> found) {
        Map<Long, List<InsuranceCoverageResponse>> covered =
                coverages.activeByAncillary(found.stream().map(FlightCabinAncillary::getAncillary).toList());
        return found.stream()
                .sorted(Comparator.comparing(FlightCabinAncillary::getCabinClass)
                        .thenComparing(o -> o.getAncillary().getDisplayOrder())
                        .thenComparing(o -> o.getAncillary().getName()))
                .map(o -> toResponse(o, covered.getOrDefault(o.getAncillary().getId(), List.of()))).toList();
    }

    private static FlightCabinAncillaryResponse toResponse(FlightCabinAncillary o,
                                                           List<InsuranceCoverageResponse> covered) {
        Ancillary extra = o.getAncillary();
        return FlightCabinAncillaryResponse.builder()
                .id(o.getId())
                .flightId(o.getFlightId())
                .cabinClass(o.getCabinClass())
                .ancillaryId(extra.getId())
                .type(extra.getType())
                .name(extra.getName())
                .description(extra.getDescription())
                .details(extra.getDetails())
                .price(o.getPrice())
                .maxQuantity(o.getMaxQuantity())
                .includedInFare(o.isIncludedInFare())
                .available(o.isAvailable())
                .coverages(covered)
                .build();
    }
}
