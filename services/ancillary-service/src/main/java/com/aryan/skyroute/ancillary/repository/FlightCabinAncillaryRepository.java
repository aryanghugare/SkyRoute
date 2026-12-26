package com.aryan.skyroute.ancillary.repository;

import com.aryan.skyroute.ancillary.model.FlightCabinAncillary;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Reads load the extra in the same query, since every response shows it. */
public interface FlightCabinAncillaryRepository extends JpaRepository<FlightCabinAncillary, Long> {

    @Override
    @EntityGraph(attributePaths = "ancillary")
    Optional<FlightCabinAncillary> findById(Long id);

    @EntityGraph(attributePaths = "ancillary")
    List<FlightCabinAncillary> findByIdIn(Collection<Long> ids);

    @EntityGraph(attributePaths = "ancillary")
    List<FlightCabinAncillary> findByFlightId(Long flightId);

    boolean existsByAncillaryId(Long ancillaryId);
}
