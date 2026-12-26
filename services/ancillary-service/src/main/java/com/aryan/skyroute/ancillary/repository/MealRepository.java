package com.aryan.skyroute.ancillary.repository;

import com.aryan.skyroute.ancillary.model.Meal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MealRepository extends JpaRepository<Meal, Long> {

    List<Meal> findByAirlineIdOrderByDisplayOrderAscNameAsc(Long airlineId);
}
