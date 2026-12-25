package com.aryan.skyroute.flightops.service;

import com.aryan.skyroute.common.dto.AircraftResponse;
import com.aryan.skyroute.common.dto.AirlineResponse;
import com.aryan.skyroute.common.dto.AirportResponse;
import com.aryan.skyroute.common.dto.FlightInstanceResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.enums.AircraftStatus;
import com.aryan.skyroute.common.enums.FlightStatus;
import com.aryan.skyroute.common.event.FlightInstanceCreatedEvent;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.flightops.client.AirlineClient;
import com.aryan.skyroute.flightops.client.LocationClient;
import com.aryan.skyroute.flightops.dto.FlightInstanceRequest;
import com.aryan.skyroute.flightops.dto.FlightInstanceUpdateRequest;
import com.aryan.skyroute.flightops.dto.ScheduleResult;
import com.aryan.skyroute.flightops.event.DeparturesCreated;
import com.aryan.skyroute.flightops.model.Flight;
import com.aryan.skyroute.flightops.model.FlightInstance;
import com.aryan.skyroute.flightops.model.FlightSchedule;
import com.aryan.skyroute.flightops.repository.FlightInstanceRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Creates and changes departures. All writes of one airline run one after the other (lockAirline). */
@Service
@RequiredArgsConstructor
public class FlightInstanceService {

    private static final Set<FlightStatus> FINAL = EnumSet.of(FlightStatus.CANCELLED, FlightStatus.COMPLETED);

    private final FlightInstanceRepository instances;
    private final FlightService flights;
    private final AirlineClient airlines;
    private final LocationClient locations;
    private final OwnAirline ownAirline;
    private final FlightAssembler assembler;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    public FlightInstanceResponse get(Long id) {
        return assembler.toResponse(instances.findById(id).orElseThrow(() -> notFound(id)));
    }

    /** For other services. Unknown ids are left out. */
    public List<FlightInstanceResponse> getAll(Collection<Long> ids) {
        return assembler.toInstances(instances.findByIdIn(ids));
    }

    /** Every filter is optional. */
    public PageResponse<FlightInstanceResponse> listOwn(CurrentUser user, Long flightId, Long departureAirportId,
                                                        Long arrivalAirportId, LocalDate date, int page, int size) {
        Long airlineId = ownAirline.of(user).id();
        Specification<FlightInstance> spec = (instance, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            all.add(cb.equal(instance.get("airlineId"), airlineId));
            if (flightId != null) {
                all.add(cb.equal(instance.get("flight").get("id"), flightId));
            }
            if (departureAirportId != null) {
                all.add(cb.equal(instance.get("departureAirportId"), departureAirportId));
            }
            if (arrivalAirportId != null) {
                all.add(cb.equal(instance.get("arrivalAirportId"), arrivalAirportId));
            }
            if (date != null) {
                all.add(cb.greaterThanOrEqualTo(instance.get("departureTime"), date.atStartOfDay()));
                all.add(cb.lessThan(instance.get("departureTime"), date.plusDays(1).atStartOfDay()));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
        Page<FlightInstance> result =
                instances.findAll(spec, PageRequest.of(page, size, Sort.by("departureAt", "id")));
        return new PageResponse<>(assembler.toInstances(result.getContent()), page, size,
                result.getTotalElements(), result.getTotalPages());
    }

    public FlightInstanceResponse create(CurrentUser user, FlightInstanceRequest request) {
        Flight flight = flights.findOwn(ownAirline.approved(user), request.flightId());
        Plan plan = plan(flight, request.terminal(), request.gate());
        FlightTimes times = plan.times(request.departureTime(), request.arrivalTime());
        Created created = transaction.execute(tx -> createAll(plan, null, List.of(times)));
        if (!created.skipped().isEmpty()) {
            throw new ConflictException("Departure not created: " + created.skipped().getFirst().reason());
        }
        return assembler.toResponse(created.instances().getFirst());
    }

    public FlightInstanceResponse update(CurrentUser user, Long id, FlightInstanceUpdateRequest request) {
        AirlineResponse airline = ownAirline.approved(user);
        FlightInstance current = instances.findById(id)
                .filter(i -> i.getAirlineId().equals(airline.id()))
                .orElseThrow(() -> notFound(id));
        Map<Long, String> zones = zones(current.getDepartureAirportId(), current.getArrivalAirportId());
        FlightTimes times = FlightTimes.of(
                request.departureTime(), zones.get(current.getDepartureAirportId()),
                request.arrivalTime(), zones.get(current.getArrivalAirportId()));

        FlightInstance updated = transaction.execute(tx -> {
            instances.lockAirline(airline.id());
            FlightInstance instance = instances.findById(id).orElseThrow(() -> notFound(id));
            if (FINAL.contains(instance.getStatus())) {
                throw new ConflictException("This departure is " + instance.getStatus() + " and cannot be changed");
            }
            boolean moved = !instance.getDepartureAt().equals(times.departureAt())
                    || !instance.getArrivalAt().equals(times.arrivalAt());
            if (moved) {
                String problem = findProblem(times, instance.getAircraftId(), instance.getFlight().getId(),
                        instances.findBusy(instance.getAircraftId(), instance.getFlight().getId(),
                                times.departureAt(), times.arrivalAt()).stream()
                                .filter(other -> !other.getId().equals(id)).toList());
                if (problem != null) {
                    throw new ConflictException("Departure not changed: " + problem);
                }
                apply(instance, times);
            }
            instance.setStatus(request.status());
            instance.setTerminal(request.terminal());
            instance.setGate(request.gate());
            return instance;
        });
        return assembler.toResponse(updated);
    }

    /** What all departures of one flight have in common; needs calls to other services. */
    Plan plan(Flight flight, String terminal, String gate) {
        if (!flight.isActive()) {
            throw new ConflictException("Flight " + flight.getFlightNumber() + " is inactive");
        }
        AircraftResponse aircraft = airlines.getAircraft(flight.getAircraftId());
        if (aircraft.status() != AircraftStatus.ACTIVE) {
            throw new ConflictException("Aircraft " + aircraft.code() + " is " + aircraft.status());
        }
        Map<Long, String> zones = zones(flight.getDepartureAirportId(), flight.getArrivalAirportId());
        return new Plan(flight, aircraft.seatingCapacity(), zones.get(flight.getDepartureAirportId()),
                zones.get(flight.getArrivalAirportId()), terminal, gate);
    }

    /** Must run in a transaction. Creates what is possible and reports the rest. */
    Created createAll(Plan plan, FlightSchedule schedule, List<FlightTimes> wanted) {
        Flight flight = plan.flight();
        instances.lockAirline(flight.getAirlineId());
        Instant from = wanted.stream().map(FlightTimes::departureAt).min(Comparator.naturalOrder()).orElseThrow();
        Instant to = wanted.stream().map(FlightTimes::arrivalAt).max(Comparator.naturalOrder()).orElseThrow();
        List<FlightInstance> busy =
                new ArrayList<>(instances.findBusy(flight.getAircraftId(), flight.getId(), from, to));

        List<FlightInstance> created = new ArrayList<>();
        List<ScheduleResult.SkippedDeparture> skipped = new ArrayList<>();
        for (FlightTimes times : wanted) {
            String problem = findProblem(times, flight.getAircraftId(), flight.getId(), busy);
            if (problem != null) {
                skipped.add(new ScheduleResult.SkippedDeparture(times.departure(), problem));
                continue;
            }
            FlightInstance instance = new FlightInstance();
            instance.setFlight(flight);
            instance.setSchedule(schedule);
            instance.setAirlineId(flight.getAirlineId());
            instance.setAircraftId(flight.getAircraftId());
            instance.setDepartureAirportId(flight.getDepartureAirportId());
            instance.setArrivalAirportId(flight.getArrivalAirportId());
            instance.setTotalSeats(plan.seats());
            instance.setTerminal(plan.terminal());
            instance.setGate(plan.gate());
            apply(instance, times);
            created.add(instance);
            busy.add(instance);
        }
        instances.saveAll(created);
        if (!created.isEmpty()) {
            events.publishEvent(new DeparturesCreated(created.stream().map(i -> FlightInstanceCreatedEvent.builder()
                    .eventId(UUID.randomUUID().toString())
                    .flightInstanceId(i.getId())
                    .flightId(flight.getId())
                    .aircraftId(i.getAircraftId())
                    .occurredAt(Instant.now())
                    .build()).toList()));
        }
        return new Created(created, skipped);
    }

    private static String findProblem(FlightTimes times, Long aircraftId, Long flightId, List<FlightInstance> busy) {
        if (times.departureAt().isBefore(Instant.now())) {
            return "the departure time has already passed";
        }
        for (FlightInstance other : busy) {
            if (other.getFlight().getId().equals(flightId) && other.getDepartureAt().equals(times.departureAt())) {
                return "this flight already departs at that time";
            }
            if (other.getAircraftId().equals(aircraftId) && other.overlaps(times.departureAt(), times.arrivalAt())) {
                return "the aircraft is flying " + other.getFlight().getFlightNumber() + " at that time";
            }
        }
        return null;
    }

    private static void apply(FlightInstance instance, FlightTimes times) {
        instance.setDepartureTime(times.departure());
        instance.setArrivalTime(times.arrival());
        instance.setDepartureAt(times.departureAt());
        instance.setArrivalAt(times.arrivalAt());
        instance.setDurationMinutes(times.durationMinutes());
    }

    private Map<Long, String> zones(Long departureAirportId, Long arrivalAirportId) {
        Map<Long, String> zones = locations.getAirports(List.of(departureAirportId, arrivalAirportId)).stream()
                .collect(Collectors.toMap(AirportResponse::id, AirportResponse::timeZone));
        if (zones.size() < 2) {
            throw new ConflictException("An airport of this flight no longer exists");
        }
        return zones;
    }

    private static ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Departure not found with id " + id);
    }

    record Plan(Flight flight, int seats, String departureZone, String arrivalZone, String terminal, String gate) {

        FlightTimes times(LocalDateTime departure, LocalDateTime arrival) {
            return FlightTimes.of(departure, departureZone, arrival, arrivalZone);
        }
    }

    record Created(List<FlightInstance> instances, List<ScheduleResult.SkippedDeparture> skipped) {
    }
}
