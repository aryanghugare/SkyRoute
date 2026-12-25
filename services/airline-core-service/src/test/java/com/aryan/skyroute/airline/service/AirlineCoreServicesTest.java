package com.aryan.skyroute.airline.service;

import com.aryan.skyroute.airline.dto.AircraftRequest;
import com.aryan.skyroute.airline.dto.AirlineRequest;
import com.aryan.skyroute.airline.model.Aircraft;
import com.aryan.skyroute.airline.model.Airline;
import com.aryan.skyroute.airline.repository.AircraftRepository;
import com.aryan.skyroute.airline.repository.AirlineRepository;
import com.aryan.skyroute.common.dto.AircraftResponse;
import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.enums.AirlineStatus;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AirlineCoreServicesTest {

    private final AirlineRepository airlineRepository = mock(AirlineRepository.class);
    private final AircraftRepository aircraftRepository = mock(AircraftRepository.class);
    private final AirlineService airlines = new AirlineService(airlineRepository);
    private final AircraftService aircraft = new AircraftService(aircraftRepository, airlines);

    private final Airline airline = new Airline();

    @BeforeEach
    void setUp() {
        airline.setId(1L);
        airline.setOwnerId(10L);
        when(airlineRepository.findById(1L)).thenReturn(Optional.of(airline));
        when(airlineRepository.findByOwnerId(10L)).thenReturn(Optional.of(airline));
        when(airlineRepository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        when(aircraftRepository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    private static AirlineRequest airlineRequest() {
        return new AirlineRequest("ai", "aic", "Air India", null, "India", null, null, null, null, null, null, null);
    }

    private static AircraftRequest aircraftRequest(Integer economy, Integer business) {
        return new AircraftRequest("vt-ana", "A320", "Airbus", economy, null, business, null,
                null, null, null, null, null, null);
    }

    @Test
    void aNewAirlineWaitsForApproval() {
        AirlineResponse created = airlines.register(20L, airlineRequest());
        assertThat(created.status()).isEqualTo(AirlineStatus.PENDING);
        assertThat(created.ownerId()).isEqualTo(20L);
        assertThat(created.iataCode()).isEqualTo("AI");
    }

    @Test
    void anOwnerHasOnlyOneAirline() {
        when(airlineRepository.existsByOwnerId(10L)).thenReturn(true);
        assertThatThrownBy(() -> airlines.register(10L, airlineRequest())).isInstanceOf(ConflictException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "PENDING,   ACTIVE,    true",
            "PENDING,   SUSPENDED, false",
            "ACTIVE,    SUSPENDED, true",
            "ACTIVE,    ACTIVE,    false",
            "SUSPENDED, ACTIVE,    true",
            "SUSPENDED, BANNED,    true",
            "BANNED,    ACTIVE,    false"})
    void statusLifecycle(AirlineStatus from, AirlineStatus to, boolean allowed) {
        airline.setStatus(from);
        if (allowed) {
            assertThat(airlines.changeStatus(1L, to).status()).isEqualTo(to);
        } else {
            assertThatThrownBy(() -> airlines.changeStatus(1L, to)).isInstanceOf(ConflictException.class);
            assertThat(airline.getStatus()).isEqualTo(from);
        }
    }

    @Test
    void anApprovedAirlineCannotBeDeleted() {
        airline.setStatus(AirlineStatus.ACTIVE);
        assertThatThrownBy(() -> airlines.withdraw(10L)).isInstanceOf(ConflictException.class);
        verify(airlineRepository, never()).delete(any());
    }

    @Test
    void capacityIsTheSumOfTheCabins() {
        AircraftResponse created = aircraft.create(10L, aircraftRequest(150, 12));
        assertThat(created.seatingCapacity()).isEqualTo(162);
        assertThat(created.code()).isEqualTo("VT-ANA");
        assertThatThrownBy(() -> aircraft.create(10L, aircraftRequest(0, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void anotherOwnersAircraftLooksLikeItDoesNotExist() {
        Aircraft existing = new Aircraft();
        existing.setAirline(airline);
        when(aircraftRepository.findById(5L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> aircraft.getOwn(99L, 5L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> aircraft.update(99L, 5L, aircraftRequest(1, 1)))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(aircraft.getOwn(10L, 5L)).isNotNull();
    }
}
