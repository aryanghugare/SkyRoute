package com.aryan.skyroute.ancillary.repository;

import com.aryan.skyroute.ancillary.model.Ancillary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AncillaryRepository extends JpaRepository<Ancillary, Long> {

    List<Ancillary> findByAirlineIdOrderByDisplayOrderAscNameAsc(Long airlineId);
}
