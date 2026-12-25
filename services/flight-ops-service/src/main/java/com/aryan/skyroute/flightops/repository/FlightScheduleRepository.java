package com.aryan.skyroute.flightops.repository;

import com.aryan.skyroute.flightops.model.FlightSchedule;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FlightScheduleRepository extends JpaRepository<FlightSchedule, Long> {

    boolean existsByFlightId(Long flightId);

    @Override
    @EntityGraph(attributePaths = {"flight", "operatingDays"})
    Optional<FlightSchedule> findById(Long id);

    @EntityGraph(attributePaths = {"flight", "operatingDays"})
    List<FlightSchedule> findByFlightAirlineIdOrderByIdDesc(Long airlineId);
}
