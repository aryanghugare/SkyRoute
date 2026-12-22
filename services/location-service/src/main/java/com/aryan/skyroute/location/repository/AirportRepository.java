package com.aryan.skyroute.location.repository;

import com.aryan.skyroute.location.model.Airport;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Every read loads the city in the same query, since each response contains it. */
public interface AirportRepository extends JpaRepository<Airport, Long> {

    @Override
    @EntityGraph(attributePaths = "city")
    Optional<Airport> findById(Long id);

    @Override
    @EntityGraph(attributePaths = "city")
    List<Airport> findAll(Sort sort);

    @EntityGraph(attributePaths = "city")
    List<Airport> findByIdIn(Collection<Long> ids);

    @EntityGraph(attributePaths = "city")
    List<Airport> findByCityIdOrderByName(Long cityId);

    boolean existsByCityId(Long cityId);

    boolean existsByIataCode(String iataCode);

    boolean existsByIataCodeAndIdNot(String iataCode, Long id);
}
