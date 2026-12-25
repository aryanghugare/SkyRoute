package com.aryan.skyroute.flightops.service;

import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.enums.FlightStatus;
import com.aryan.skyroute.common.enums.RecurrenceType;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.flightops.dto.FlightScheduleRequest;
import com.aryan.skyroute.flightops.dto.FlightScheduleResponse;
import com.aryan.skyroute.flightops.dto.ScheduleResult;
import com.aryan.skyroute.flightops.dto.StopResult;
import com.aryan.skyroute.flightops.client.SeatClient;
import com.aryan.skyroute.flightops.model.FlightInstance;
import com.aryan.skyroute.flightops.model.Flight;
import com.aryan.skyroute.flightops.model.FlightSchedule;
import com.aryan.skyroute.flightops.repository.FlightInstanceRepository;
import com.aryan.skyroute.flightops.repository.FlightScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FlightScheduleService {

    private static final int MAX_DAYS = 366;

    private final FlightScheduleRepository schedules;
    private final FlightInstanceRepository instances;
    private final FlightService flights;
    private final FlightInstanceService departures;
    private final OwnAirline ownAirline;
    private final SeatClient seats;
    private final TransactionTemplate transaction;

    public List<FlightScheduleResponse> listOwn(CurrentUser user) {
        return schedules.findByFlightAirlineIdOrderByIdDesc(ownAirline.of(user).id()).stream()
                .map(FlightScheduleService::toResponse).toList();
    }

    public FlightScheduleResponse getOwn(CurrentUser user, Long id) {
        return toResponse(findOwn(ownAirline.of(user), id));
    }

    /** Creates the schedule and all its departures. Dates that clash are skipped and reported. */
    public ScheduleResult create(CurrentUser user, FlightScheduleRequest request) {
        Flight flight = flights.findOwn(ownAirline.approved(user), request.flightId());
        FlightSchedule schedule = toSchedule(flight, request);
        List<LocalDate> dates = schedule.getStartDate().datesUntil(schedule.getEndDate().plusDays(1))
                .filter(schedule::operatesOn).toList();
        if (dates.isEmpty()) {
            throw new BadRequestException("No date between start and end falls on the chosen days");
        }
        FlightInstanceService.Plan plan = departures.plan(flight, request.terminal(), request.gate());
        List<FlightTimes> times = dates.stream().map(date -> plan.times(
                date.atTime(request.departureTime()),
                date.plusDays(request.arrivalDayOffset()).atTime(request.arrivalTime()))).toList();

        return transaction.execute(tx -> {
            schedules.save(schedule);
            FlightInstanceService.Created created = departures.createAll(plan, schedule, times);
            if (created.instances().isEmpty()) {
                // Rolls back the schedule as well.
                throw new ConflictException("No departure could be created: " + created.skipped().getFirst().reason());
            }
            return new ScheduleResult(toResponse(schedule), created.instances().size(), created.skipped());
        });
    }

    /**
     * Cancels the departures that are still to come, except those with bookings: the airline cancels
     * these one by one if it really wants to. The schedule stays as a record.
     */
    public StopResult stop(CurrentUser user, Long id) {
        AirlineResponse airline = ownAirline.of(user);
        findOwn(airline, id);
        List<Long> upcoming = instances.findUpcoming(id, Instant.now()).stream().map(FlightInstance::getId).toList();
        Set<Long> withBookings = upcoming.isEmpty() ? Set.of() : seats.findWithBookings(upcoming);
        return transaction.execute(tx -> {
            instances.lockAirline(airline.id());
            FlightSchedule schedule = findOwn(airline, id);
            schedule.setActive(false);
            Map<Boolean, List<FlightInstance>> booked = instances.findUpcoming(id, Instant.now()).stream()
                    .collect(Collectors.partitioningBy(i -> withBookings.contains(i.getId())));
            booked.get(false).forEach(i -> i.setStatus(FlightStatus.CANCELLED));
            return new StopResult(toResponse(schedule), booked.get(false).size(),
                    booked.get(true).stream().map(FlightInstance::getDepartureTime).sorted().toList());
        });
    }

    private FlightSchedule findOwn(AirlineResponse airline, Long id) {
        return schedules.findById(id)
                .filter(s -> s.getFlight().getAirlineId().equals(airline.id()))
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with id " + id));
    }

    private static FlightSchedule toSchedule(Flight flight, FlightScheduleRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new BadRequestException("End date must not be before the start date");
        }
        if (request.endDate().isAfter(request.startDate().plusDays(MAX_DAYS - 1))) {
            throw new BadRequestException("A schedule can cover at most one year");
        }
        boolean custom = request.recurrenceType() == RecurrenceType.CUSTOM;
        if (custom && (request.operatingDays() == null || request.operatingDays().isEmpty())) {
            throw new BadRequestException("Choose the operating days");
        }
        FlightSchedule schedule = new FlightSchedule();
        schedule.setFlight(flight);
        schedule.setDepartureTime(request.departureTime());
        schedule.setArrivalTime(request.arrivalTime());
        schedule.setArrivalDayOffset(request.arrivalDayOffset());
        schedule.setStartDate(request.startDate());
        schedule.setEndDate(request.endDate());
        schedule.setRecurrenceType(request.recurrenceType());
        if (custom) {
            schedule.setOperatingDays(EnumSet.copyOf(request.operatingDays()));
        }
        return schedule;
    }

    private static FlightScheduleResponse toResponse(FlightSchedule s) {
        return FlightScheduleResponse.builder()
                .id(s.getId())
                .flightId(s.getFlight().getId())
                .flightNumber(s.getFlight().getFlightNumber())
                .departureTime(s.getDepartureTime())
                .arrivalTime(s.getArrivalTime())
                .arrivalDayOffset(s.getArrivalDayOffset())
                .startDate(s.getStartDate())
                .endDate(s.getEndDate())
                .recurrenceType(s.getRecurrenceType())
                .operatingDays(Set.copyOf(s.getOperatingDays()))
                .active(s.isActive())
                .build();
    }
}
