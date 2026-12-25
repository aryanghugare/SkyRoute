package com.aryan.skyroute.flightops.service;

import com.aryan.skyroute.common.dto.AircraftResponse;
import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.dto.AirportResponse;
import com.aryan.skyroute.common.enums.AircraftStatus;
import com.aryan.skyroute.common.enums.AirlineStatus;
import com.aryan.skyroute.common.enums.FlightStatus;
import com.aryan.skyroute.common.enums.RecurrenceType;
import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ForbiddenException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.flightops.client.AirlineClient;
import com.aryan.skyroute.flightops.client.LocationClient;
import com.aryan.skyroute.flightops.client.SeatClient;
import com.aryan.skyroute.flightops.dto.FlightInstanceUpdateRequest;
import com.aryan.skyroute.flightops.dto.FlightRequest;
import com.aryan.skyroute.flightops.dto.FlightScheduleRequest;
import com.aryan.skyroute.flightops.dto.ScheduleResult;
import com.aryan.skyroute.flightops.dto.StopResult;
import com.aryan.skyroute.flightops.model.FlightSchedule;
import com.aryan.skyroute.flightops.event.DeparturesCreated;
import com.aryan.skyroute.flightops.model.Flight;
import com.aryan.skyroute.flightops.model.FlightInstance;
import com.aryan.skyroute.flightops.repository.FlightInstanceRepository;
import com.aryan.skyroute.flightops.repository.FlightRepository;
import com.aryan.skyroute.flightops.repository.FlightScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FlightPlanningTest {

    private static final CurrentUser OWNER = new CurrentUser(10L, "o@example.com", UserRole.ROLE_AIRLINE_OWNER);
    /** A Monday, always in the future. */
    private static final LocalDate MONDAY = LocalDate.now().plusDays(7).with(TemporalAdjusters.next(DayOfWeek.MONDAY));

    private final FlightRepository flightRepository = mock(FlightRepository.class);
    private final FlightScheduleRepository scheduleRepository = mock(FlightScheduleRepository.class);
    private final FlightInstanceRepository instanceRepository = mock(FlightInstanceRepository.class);
    private final AirlineClient airlines = mock(AirlineClient.class);
    private final LocationClient locations = mock(LocationClient.class);
    private final SeatClient seats = mock(SeatClient.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);

    private final TransactionTemplate transaction = new TransactionTemplate(mock(PlatformTransactionManager.class));
    private final OwnAirline ownAirline = new OwnAirline(airlines);
    private final FlightAssembler assembler = new FlightAssembler(airlines, locations, seats);
    private final FlightService flights = new FlightService(
            flightRepository, scheduleRepository, instanceRepository, airlines, locations, ownAirline, assembler);
    private final FlightInstanceService departures = new FlightInstanceService(instanceRepository, flights, airlines,
            locations, ownAirline, assembler, events, transaction);
    private final FlightScheduleService schedules = new FlightScheduleService(
            scheduleRepository, instanceRepository, flights, departures, ownAirline, seats, transaction);

    private final Flight flight = flight(1L, "SR101");

    @BeforeEach
    void setUp() {
        airlineIs(AirlineStatus.ACTIVE);
        when(airlines.getAircraft(7L)).thenReturn(
                AircraftResponse.builder().id(7L).airlineId(3L).code("VT-SKA").seatingCapacity(68)
                        .status(AircraftStatus.ACTIVE).build());
        when(locations.getAirports(anyCollection())).thenReturn(List.of(airport(1L), airport(2L)));
        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(flightRepository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    private void airlineIs(AirlineStatus status) {
        when(airlines.getAirlineByOwner(10L)).thenReturn(
                AirlineResponse.builder().id(3L).name("Sky Air").iataCode("SR").status(status).build());
    }

    private static AirportResponse airport(Long id) {
        return AirportResponse.builder().id(id).timeZone("Asia/Kolkata").build();
    }

    private static Flight flight(Long id, String number) {
        Flight flight = new Flight();
        flight.setId(id);
        flight.setFlightNumber(number);
        flight.setAirlineId(3L);
        flight.setAircraftId(7L);
        flight.setDepartureAirportId(1L);
        flight.setArrivalAirportId(2L);
        return flight;
    }

    private static FlightScheduleRequest schedule(RecurrenceType type, LocalDate end, Set<DayOfWeek> days) {
        return new FlightScheduleRequest(1L, LocalTime.of(8, 0), LocalTime.of(10, 0), 0, MONDAY, end, type, days,
                null, null);
    }

    @ParameterizedTest
    @CsvSource({"NONE, 1", "DAILY, 14", "WEEKLY, 2", "CUSTOM, 4"})
    void recurrenceDecidesTheDates(RecurrenceType type, int expected) {
        ScheduleResult result = schedules.create(OWNER,
                schedule(type, MONDAY.plusDays(13), Set.of(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)));
        assertThat(result.departuresCreated()).isEqualTo(expected);
        assertThat(result.skipped()).isEmpty();
    }

    @Test
    void datesWhereTheAircraftIsBusyAreSkippedAndExplained() {
        FlightInstance other = new FlightInstance();
        other.setFlight(flight(2L, "SR202"));
        other.setAircraftId(7L);
        FlightTimes tuesday = FlightTimes.of(MONDAY.plusDays(1).atTime(9, 30), "Asia/Kolkata",
                MONDAY.plusDays(1).atTime(11, 0), "Asia/Kolkata");
        other.setDepartureAt(tuesday.departureAt());
        other.setArrivalAt(tuesday.arrivalAt());
        when(instanceRepository.findBusy(any(), any(), any(), any())).thenReturn(List.of(other));

        ScheduleResult result = schedules.create(OWNER, schedule(RecurrenceType.DAILY, MONDAY.plusDays(2), null));

        assertThat(result.departuresCreated()).isEqualTo(2);
        assertThat(result.skipped()).containsExactly(new ScheduleResult.SkippedDeparture(
                MONDAY.plusDays(1).atTime(8, 0), "the aircraft is flying SR202 at that time"));
        ArgumentCaptor<Object> published = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(published.capture());
        assertThat(((DeparturesCreated) published.getValue()).events()).hasSize(2);
    }

    @Test
    void aScheduleInThePastCreatesNothing() {
        LocalDate past = LocalDate.now().minusDays(5);
        FlightScheduleRequest request = new FlightScheduleRequest(1L, LocalTime.of(8, 0), LocalTime.of(10, 0), 0,
                past, past.plusDays(2), RecurrenceType.DAILY, null, null, null);
        assertThatThrownBy(() -> schedules.create(OWNER, request))
                .isInstanceOf(ConflictException.class).hasMessageContaining("already passed");
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void onlyApprovedAirlinesCanPlanFlights() {
        airlineIs(AirlineStatus.SUSPENDED);
        assertThatThrownBy(() -> schedules.create(OWNER, schedule(RecurrenceType.DAILY, MONDAY, null)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void anotherAirlinesFlightLooksLikeItDoesNotExist() {
        Flight foreign = flight(5L, "XX1");
        when(flightRepository.findById(5L)).thenReturn(Optional.of(foreign));
        ReflectionTestUtils.setField(foreign, "airlineId", 99L);
        assertThatThrownBy(() -> flights.setActive(OWNER, 5L, false)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void flightNumbersStartWithTheAirlineCode() {
        assertThatThrownBy(() -> flights.create(OWNER, new FlightRequest("AI101", 7L, 1L, 2L)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("SR");
    }

    @Test
    void stoppingAScheduleKeepsDeparturesWithBookings() {
        FlightSchedule schedule = new FlightSchedule();
        schedule.setFlight(flight);
        when(scheduleRepository.findById(4L)).thenReturn(Optional.of(schedule));
        FlightInstance empty = new FlightInstance();
        empty.setId(20L);
        FlightInstance booked = new FlightInstance();
        booked.setId(21L);
        booked.setDepartureTime(MONDAY.atTime(8, 0));
        when(instanceRepository.findUpcoming(any(), any())).thenReturn(List.of(empty, booked));
        when(seats.findWithBookings(List.of(20L, 21L))).thenReturn(Set.of(21L));

        StopResult result = schedules.stop(OWNER, 4L);

        assertThat(result.cancelled()).isEqualTo(1);
        assertThat(result.keptWithBookings()).containsExactly(MONDAY.atTime(8, 0));
        assertThat(empty.getStatus()).isEqualTo(FlightStatus.CANCELLED);
        assertThat(booked.getStatus()).isEqualTo(FlightStatus.SCHEDULED);
        assertThat(schedule.isActive()).isFalse();
    }

    @Test
    void aCancelledDepartureIsFinal() {
        FlightInstance cancelled = new FlightInstance();
        cancelled.setFlight(flight);
        cancelled.setAirlineId(3L);
        cancelled.setAircraftId(7L);
        cancelled.setDepartureAirportId(1L);
        cancelled.setArrivalAirportId(2L);
        cancelled.setStatus(FlightStatus.CANCELLED);
        when(instanceRepository.findById(9L)).thenReturn(Optional.of(cancelled));
        FlightInstanceUpdateRequest request = new FlightInstanceUpdateRequest(MONDAY.atTime(8, 0),
                MONDAY.atTime(10, 0), FlightStatus.SCHEDULED, null, null);
        assertThatThrownBy(() -> departures.update(OWNER, 9L, request)).isInstanceOf(ConflictException.class);
    }
}
