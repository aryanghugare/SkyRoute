package com.aryan.skyroute.seat.repository;

import com.aryan.skyroute.seat.model.SeatMap;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SeatMapRepository extends JpaRepository<SeatMap, Long> {

    @Override
    @EntityGraph(attributePaths = {"cabinClass", "seats"})
    Optional<SeatMap> findById(Long id);

    @EntityGraph(attributePaths = {"cabinClass", "seats"})
    Optional<SeatMap> findByCabinClassId(Long cabinClassId);

    @EntityGraph(attributePaths = {"cabinClass", "seats"})
    List<SeatMap> findByCabinClassAircraftId(Long aircraftId);

    boolean existsByCabinClassId(Long cabinClassId);

    void deleteByCabinClassId(Long cabinClassId);

    /** Until the transaction ends, nobody else can change the seat maps of this aircraft. */
    @Query(value = "SELECT CAST(pg_advisory_xact_lock(:aircraftId) AS text)", nativeQuery = true)
    String lockAircraft(Long aircraftId);
}
