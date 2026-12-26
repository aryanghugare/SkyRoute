package com.aryan.skyroute.ancillary.repository;

import com.aryan.skyroute.ancillary.model.FlightMeal;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Reads load the meal in the same query, since every response shows it. */
public interface FlightMealRepository extends JpaRepository<FlightMeal, Long> {

    @Override
    @EntityGraph(attributePaths = "meal")
    Optional<FlightMeal> findById(Long id);

    @EntityGraph(attributePaths = "meal")
    List<FlightMeal> findByIdIn(Collection<Long> ids);

    @EntityGraph(attributePaths = "meal")
    List<FlightMeal> findByFlightId(Long flightId);

    boolean existsByMealId(Long mealId);
}
