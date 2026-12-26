package com.aryan.skyroute.pricing.repository;

import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.pricing.model.Fare;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Reads load rules and baggage in the same query, since every response shows them. */
public interface FareRepository extends JpaRepository<Fare, Long> {

    @Override
    @EntityGraph(attributePaths = {"rules", "baggagePolicy"})
    Optional<Fare> findById(Long id);

    @EntityGraph(attributePaths = {"rules", "baggagePolicy"})
    List<Fare> findByFlightId(Long flightId);

    @EntityGraph(attributePaths = {"rules", "baggagePolicy"})
    List<Fare> findByAirlineId(Long airlineId);

    @EntityGraph(attributePaths = {"rules", "baggagePolicy"})
    List<Fare> findByFlightIdInAndCabinClass(Collection<Long> flightIds, CabinClassType cabinClass);

    boolean existsByFlightIdAndCabinClassAndNameIgnoreCase(Long flightId, CabinClassType cabinClass, String name);

    boolean existsByFlightIdAndCabinClassAndNameIgnoreCaseAndIdNot(Long flightId, CabinClassType cabinClass,
                                                                   String name, Long id);
}
