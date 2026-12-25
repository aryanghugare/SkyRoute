package com.aryan.skyroute.airline.repository;

import com.aryan.skyroute.airline.model.Aircraft;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AircraftRepository extends JpaRepository<Aircraft, Long> {

    List<Aircraft> findByAirlineOwnerIdOrderByCode(Long ownerId);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);
}
