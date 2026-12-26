package com.aryan.skyroute.pricing.service;

import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.dto.CabinClassResponse;
import com.aryan.skyroute.common.dto.FareResponse;
import com.aryan.skyroute.common.dto.FlightResponse;
import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.common.enums.FareType;
import com.aryan.skyroute.common.enums.UserRole;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FareServiceTest {

    private static final CurrentUser OWNER = new CurrentUser(10L, "o@example.com", UserRole.ROLE_AIRLINE_OWNER);

    private final FareRepository repository = mock(FareRepository.class);
    private final AirlineClient airlines = mock(AirlineClient.class);
    private final FlightClient flights = mock(FlightClient.class);
    private final SeatClient seats = mock(SeatClient.class);
    private final FareService service = new FareService(repository, airlines, flights, seats);

    @BeforeEach
    void airline3FliesFlight5WithAircraft7() {
        when(airlines.getAirlineByOwner(10L)).thenReturn(AirlineResponse.builder().id(3L).build());
        when(flights.getFlight(5L)).thenReturn(
                FlightResponse.builder().id(5L).flightNumber("SR101").airlineId(3L).aircraftId(7L).build());
        when(seats.getCabinClass(1L)).thenReturn(
                CabinClassResponse.builder().id(1L).aircraftId(7L).type(CabinClassType.ECONOMY).build());
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    private static FareRequest request(String base, String taxes) {
        return new FareRequest(" Saver ", FareType.BASIC, 5L, 1L, new BigDecimal(base), new BigDecimal(taxes),
                null, null);
    }

    private static Fare fare(Long id, Long flightId, String base) {
        Fare fare = new Fare();
        fare.setId(id);
        fare.setAirlineId(3L);
        fare.setFlightId(flightId);
        fare.setCabinClassId(1L);
        fare.setCabinClass(CabinClassType.ECONOMY);
        fare.setBaseFare(new BigDecimal(base));
        fare.setTaxesAndFees(BigDecimal.ZERO);
        fare.setAirlineFees(BigDecimal.ZERO);
        return fare;
    }

    @Test
    void totalIsTheExactSumAndTheCabinComesFromSeatService() {
        FareResponse fare = service.create(OWNER, request("4999.10", "899.20"));

        assertThat(fare.totalPrice()).isEqualByComparingTo("5898.30");
        assertThat(fare.cabinClass()).isEqualTo(CabinClassType.ECONOMY);
        assertThat(fare.name()).isEqualTo("Saver");
        assertThat(fare.benefits().loungeAccess()).isFalse();
    }

    @Test
    void anotherAirlinesFlightLooksLikeItDoesNotExist() {
        when(airlines.getAirlineByOwner(10L)).thenReturn(AirlineResponse.builder().id(99L).build());

        assertThatThrownBy(() -> service.create(OWNER, request("100", "0")))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void cabinMustBeOnTheAircraftOfTheFlight() {
        when(seats.getCabinClass(1L)).thenReturn(
                CabinClassResponse.builder().id(1L).aircraftId(8L).type(CabinClassType.ECONOMY).build());

        assertThatThrownBy(() -> service.create(OWNER, request("100", "0"))).isInstanceOf(BadRequestException.class);
    }

    @Test
    void sameNameSavedAtTheSameMomentIsAConflict() {
        when(repository.save(any())).thenThrow(new DataIntegrityViolationException("unique"));

        assertThatThrownBy(() -> service.create(OWNER, request("100", "0"))).isInstanceOf(ConflictException.class);
    }

    @Test
    void lowestFareIsPickedPerFlight() {
        when(repository.findByFlightIdInAndCabinClass(List.of(5L, 6L, 7L), CabinClassType.ECONOMY)).thenReturn(
                List.of(fare(1L, 5L, "900"), fare(2L, 5L, "99.50"), fare(3L, 6L, "1200")));

        assertThat(service.findLowest(List.of(5L, 6L, 7L), CabinClassType.ECONOMY))
                .extracting(FareResponse::flightId, FareResponse::id)
                .containsExactlyInAnyOrder(tuple(5L, 2L), tuple(6L, 3L));
    }

    @Test
    void aFareCannotMoveToAnotherFlight() {
        when(repository.findById(1L)).thenReturn(Optional.of(fare(1L, 6L, "900")));

        assertThatThrownBy(() -> service.update(OWNER, 1L, request("100", "0")))
                .isInstanceOf(BadRequestException.class);
    }
}
