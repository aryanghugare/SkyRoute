package com.aryan.skyroute.seat.repository;

import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.seat.model.CabinClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CabinClassRepository extends JpaRepository<CabinClass, Long> {

    List<CabinClass> findByAircraftId(Long aircraftId);

    boolean existsByAircraftIdAndType(Long aircraftId, CabinClassType type);
}
