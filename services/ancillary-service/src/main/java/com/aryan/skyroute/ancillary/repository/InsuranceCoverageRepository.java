package com.aryan.skyroute.ancillary.repository;

import com.aryan.skyroute.ancillary.model.InsuranceCoverage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InsuranceCoverageRepository extends JpaRepository<InsuranceCoverage, Long> {

    @Override
    @EntityGraph(attributePaths = "ancillary")
    Optional<InsuranceCoverage> findById(Long id);

    @EntityGraph(attributePaths = "ancillary")
    List<InsuranceCoverage> findByAncillaryIdInOrderByDisplayOrderAscNameAsc(Collection<Long> ancillaryIds);

    boolean existsByAncillaryId(Long ancillaryId);
}
