package com.aryan.skyroute.pricing.repository;

import com.aryan.skyroute.pricing.model.BaggagePolicy;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface BaggagePolicyRepository extends JpaRepository<BaggagePolicy, Long> {

    @Override
    @EntityGraph(attributePaths = "fare")
    Optional<BaggagePolicy> findById(Long id);

    Optional<BaggagePolicy> findByFareId(Long fareId);

    List<BaggagePolicy> findByFareAirlineIdOrderById(Long airlineId);

    boolean existsByFareId(Long fareId);

    /** Directly in the database: deleting the entity would be undone by the fare, which still refers to it. */
    @Modifying
    @Transactional
    @Query("DELETE FROM BaggagePolicy x WHERE x.id = :id")
    void removeById(Long id);
}
