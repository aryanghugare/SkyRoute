package com.aryan.skyroute.booking.service;

import com.aryan.skyroute.booking.client.AncillaryClient;
import com.aryan.skyroute.booking.client.FlightClient;
import com.aryan.skyroute.booking.client.PricingClient;
import com.aryan.skyroute.booking.client.SeatClient;
import com.aryan.skyroute.booking.dto.BookingRequest;
import com.aryan.skyroute.booking.dto.PassengerRequest;
import com.aryan.skyroute.booking.model.BookedFlight;
import com.aryan.skyroute.booking.model.BookedItem;
import com.aryan.skyroute.booking.model.Booking;
import com.aryan.skyroute.booking.model.Passenger;
import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.dto.FlightCabinAncillaryResponse;
import com.aryan.skyroute.common.dto.FlightInstanceResponse;
import com.aryan.skyroute.common.dto.FlightMealResponse;
import com.aryan.skyroute.common.dto.SeatInstanceResponse;
import com.aryan.skyroute.common.enums.AirlineStatus;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.FlightStatus;
import com.aryan.skyroute.common.enums.SeatAvailabilityStatus;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Checks a request against the services that own the data and builds the booking with its price.
 * Only calls other services; saving is up to BookingService.
 */
@Component
@RequiredArgsConstructor
class BookingPlanner {

    private static final Set<FlightStatus> ON_SALE = EnumSet.of(FlightStatus.SCHEDULED, FlightStatus.DELAYED);

    private final FlightClient flights;
    private final PricingClient pricing;
    private final SeatClient seats;
    private final AncillaryClient ancillaries;

    Booking plan(BookingRequest request) {
        FlightInstanceResponse departure = flights.getFlightInstance(request.flightInstanceId());
        Instant departureAt = departure.departureTime()
                .atZone(ZoneId.of(departure.departureAirport().timeZone())).toInstant();
        checkOnSale(departure, departureAt);
        FareResponse fare = pricing.getFare(request.fareId());
        if (!fare.flightId().equals(departure.flightId())) {
            throw new BadRequestException("This fare belongs to another flight");
        }
        Booking booking = new Booking();
        booking.setAirlineId(departure.airline().id());
        booking.setFlightInstanceId(departure.id());
        booking.setDepartureAt(departureAt);
        booking.setCabinClass(fare.cabinClass());
        booking.setFlight(toBookedFlight(departure));
        booking.setFare(fare);
        BigDecimal seatTotal = addPassengers(booking, request);

        List<BookedItem> items = new ArrayList<>(meals(request, departure.flightId(), departureAt));
        items.addAll(extras(request, departure.flightId(), fare.cabinClass()));
        booking.setItems(items);

        int count = request.passengers().size();
        BigDecimal fareTotal = fare.totalPrice().multiply(BigDecimal.valueOf(count));
        BigDecimal addOnTotal = items.stream().map(BookedItem::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = fareTotal.add(seatTotal).add(addOnTotal);
        if (request.expectedTotal() != null && request.expectedTotal().compareTo(total) != 0) {
            throw new ConflictException("The price has changed: the total is now " + total + " " + fare.currency());
        }
        booking.setPassengerCount(count);
        booking.setFareTotal(fareTotal);
        booking.setSeatTotal(seatTotal);
        booking.setAddOnTotal(addOnTotal);
        booking.setTotalAmount(total);
        booking.setCurrency(fare.currency());
        booking.setContactName(request.contact().name().trim());
        booking.setContactEmail(request.contact().email());
        booking.setContactPhone(request.contact().phone());
        return booking;
    }

    private static void checkOnSale(FlightInstanceResponse departure, Instant departureAt) {
        if (departure.airline().status() != AirlineStatus.ACTIVE) {
            throw new ConflictException(departure.airline().name() + " does not sell flights at the moment");
        }
        if (!ON_SALE.contains(departure.status())) {
            throw new ConflictException("This departure is " + departure.status() + " and cannot be booked");
        }
        if (!departureAt.isAfter(Instant.now())) {
            throw new ConflictException("This flight has already departed");
        }
    }

    /** Returns what the chosen seats cost. */
    private BigDecimal addPassengers(Booking booking, BookingRequest request) {
        Set<Long> ids = request.passengers().stream().map(PassengerRequest::seatInstanceId)
                .collect(Collectors.toSet());
        if (ids.size() < request.passengers().size()) {
            throw new BadRequestException("Two passengers have the same seat");
        }
        Map<Long, SeatInstanceResponse> found = seats.getSeats(ids).stream()
                .collect(Collectors.toMap(SeatInstanceResponse::id, Function.identity()));
        BigDecimal total = BigDecimal.ZERO;
        for (PassengerRequest traveler : request.passengers()) {
            SeatInstanceResponse seat = found.get(traveler.seatInstanceId());
            if (seat == null || !seat.flightInstanceId().equals(booking.getFlightInstanceId())) {
                throw new BadRequestException("Seat " + traveler.seatInstanceId() + " is not on this departure");
            }
            if (seat.cabinClass() != booking.getCabinClass()) {
                throw new BadRequestException(
                        "Seat " + seat.seatNumber() + " is not in " + booking.getCabinClass());
            }
            if (seat.status() != SeatAvailabilityStatus.AVAILABLE) {
                throw new ConflictException("Seat " + seat.seatNumber() + " is no longer available");
            }
            Passenger passenger = new Passenger();
            passenger.setFirstName(traveler.firstName());
            passenger.setLastName(traveler.lastName());
            passenger.setDateOfBirth(traveler.dateOfBirth());
            passenger.setGender(traveler.gender());
            passenger.setNationality(traveler.nationality());
            passenger.setPassportNumber(traveler.passportNumber());
            passenger.setWheelchair(traveler.wheelchair());
            passenger.setSeatInstanceId(seat.id());
            passenger.setSeatNumber(seat.seatNumber());
            booking.addPassenger(passenger);
            total = total.add(seat.surcharge());
        }
        return total;
    }

    /** One item per kind of meal, with how many passengers chose it. */
    private List<BookedItem> meals(BookingRequest request, Long flightId, Instant departureAt) {
        Map<Long, Integer> chosen = request.passengers().stream().map(PassengerRequest::flightMealId)
                .filter(Objects::nonNull).collect(Collectors.toMap(Function.identity(), id -> 1, Integer::sum));
        if (chosen.isEmpty()) {
            return List.of();
        }
        Map<Long, FlightMealResponse> found = ancillaries.getMeals(chosen.keySet()).stream()
                .collect(Collectors.toMap(FlightMealResponse::id, Function.identity()));
        return chosen.entrySet().stream().map(choice -> {
            FlightMealResponse meal = found.get(choice.getKey());
            if (meal == null || !meal.flightId().equals(flightId)) {
                throw new BadRequestException("Meal " + choice.getKey() + " is not offered on this flight");
            }
            if (!meal.available()) {
                throw new ConflictException(meal.name() + " is no longer available");
            }
            if (meal.advanceBookingHours() != null
                    && Instant.now().plus(Duration.ofHours(meal.advanceBookingHours())).isAfter(departureAt)) {
                throw new ConflictException(meal.name() + " must be ordered at least "
                        + meal.advanceBookingHours() + " hours before departure");
            }
            return new BookedItem(BookedItem.Kind.MEAL, meal.id(), meal.name(), choice.getValue(), meal.price());
        }).toList();
    }

    private List<BookedItem> extras(BookingRequest request, Long flightId, CabinClassType cabinClass) {
        Map<Long, Integer> chosen = request.extras().stream().collect(Collectors.toMap(
                BookingRequest.ExtraRequest::flightCabinAncillaryId, BookingRequest.ExtraRequest::quantity,
                Integer::sum));
        if (chosen.isEmpty()) {
            return List.of();
        }
        Map<Long, FlightCabinAncillaryResponse> found = ancillaries.getExtras(chosen.keySet()).stream()
                .collect(Collectors.toMap(FlightCabinAncillaryResponse::id, Function.identity()));
        return chosen.entrySet().stream().map(choice -> {
            FlightCabinAncillaryResponse extra = found.get(choice.getKey());
            if (extra == null || !extra.flightId().equals(flightId) || extra.cabinClass() != cabinClass) {
                throw new BadRequestException("Extra " + choice.getKey() + " is not offered in this cabin");
            }
            if (!extra.available()) {
                throw new ConflictException(extra.name() + " is no longer available");
            }
            if (choice.getValue() > extra.maxQuantity()) {
                throw new BadRequestException("At most " + extra.maxQuantity() + " x " + extra.name());
            }
            return new BookedItem(BookedItem.Kind.EXTRA, extra.id(), extra.name(), choice.getValue(), extra.price());
        }).toList();
    }

    private static BookedFlight toBookedFlight(FlightInstanceResponse d) {
        return BookedFlight.builder()
                .flightNumber(d.flightNumber())
                .airlineName(d.airline().name())
                .airlineLogoUrl(d.airline().logoUrl())
                .aircraftModel(d.aircraft() == null ? null : d.aircraft().model())
                .departureAirportCode(d.departureAirport().iataCode())
                .departureCity(d.departureAirport().city().name())
                .departureTerminal(d.terminal())
                .departureGate(d.gate())
                .departureTime(d.departureTime())
                .arrivalAirportCode(d.arrivalAirport().iataCode())
                .arrivalCity(d.arrivalAirport().city().name())
                .arrivalTime(d.arrivalTime())
                .durationMinutes(d.durationMinutes())
                .build();
    }
}
