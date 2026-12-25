package com.aryan.skyroute.flightops.repository;

import com.aryan.skyroute.flightops.model.FlightInstance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Reads load the flight in the same query, since every response shows the flight number. */
public interface FlightInstanceRepository
        extends JpaRepository<FlightInstance, Long>, JpaSpecificationExecutor<FlightInstance> {

    @Override
    @EntityGraph(attributePaths = "flight")
    Optional<FlightInstance> findById(Long id);

    @EntityGraph(attributePaths = "flight")
    List<FlightInstance> findByIdIn(Collection<Long> ids);

    @Override
    @EntityGraph(attributePaths = "flight")
    Page<FlightInstance> findAll(Specification<FlightInstance> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "flight")
    List<FlightInstance> findAll(Specification<FlightInstance> spec);

    boolean existsByFlightId(Long flightId);

    @Query("""
            SELECT i FROM FlightInstance i
            WHERE i.schedule.id = :scheduleId AND i.departureAt > :now
              AND i.status IN (com.aryan.skyroute.common.enums.FlightStatus.SCHEDULED,
                               com.aryan.skyroute.common.enums.FlightStatus.DELAYED)
            """)
    List<FlightInstance> findUpcoming(Long scheduleId, Instant now);

    /** Departures of this flight or this aircraft that touch the period. */
    @Query("""
            SELECT i FROM FlightInstance i JOIN FETCH i.flight
            WHERE (i.aircraftId = :aircraftId OR i.flight.id = :flightId)
              AND i.status <> com.aryan.skyroute.common.enums.FlightStatus.CANCELLED
              AND i.departureAt < :to AND i.arrivalAt > :from
            """)
    List<FlightInstance> findBusy(Long aircraftId, Long flightId, Instant from, Instant to);

    /**
     * Until the transaction ends, no other transaction can change departures of this airline. Without
     * it, two requests at the same moment could both see a free aircraft and both use it.
     */
    @Query(value = "SELECT CAST(pg_advisory_xact_lock(:airlineId) AS text)", nativeQuery = true)
    String lockAirline(Long airlineId);
}
