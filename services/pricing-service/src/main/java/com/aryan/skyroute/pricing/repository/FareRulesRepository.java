package com.aryan.skyroute.pricing.repository;

import com.aryan.skyroute.pricing.model.FareRules;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface FareRulesRepository extends JpaRepository<FareRules, Long> {

    @Override
    @EntityGraph(attributePaths = "fare")
    Optional<FareRules> findById(Long id);

    Optional<FareRules> findByFareId(Long fareId);

    List<FareRules> findByFareAirlineIdOrderById(Long airlineId);

    boolean existsByFareId(Long fareId);

    /** Directly in the database: deleting the entity would be undone by the fare, which still refers to it. */
    @Modifying
    @Transactional
    @Query("DELETE FROM FareRules x WHERE x.id = :id")
    void removeById(Long id);
}
