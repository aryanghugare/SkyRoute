package com.aryan.skyroute.airline.repository;

import com.aryan.skyroute.airline.model.Airline;
import com.aryan.skyroute.common.enums.AirlineStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AirlineRepository extends JpaRepository<Airline, Long> {

    Optional<Airline> findByOwnerId(Long ownerId);

    boolean existsByOwnerId(Long ownerId);

    boolean existsByIataCodeAndIdNot(String iataCode, Long id);

    boolean existsByIcaoCodeAndIdNot(String icaoCode, Long id);

    List<Airline> findByStatusOrderByName(AirlineStatus status);

    @Query("""
            SELECT a.id FROM Airline a
            WHERE a.status = com.aryan.skyroute.common.enums.AirlineStatus.ACTIVE
              AND (:alliance = '' OR LOWER(a.alliance) = LOWER(:alliance))
            """)
    List<Long> findActiveIds(String alliance);

    /** Empty keyword = any. LOCATE instead of LIKE, so % and _ typed by a user are not wildcards. */
    @Query("""
            SELECT a FROM Airline a
            WHERE a.status IN :statuses
              AND (LOCATE(LOWER(:keyword), LOWER(a.name)) > 0
                OR LOCATE(LOWER(:keyword), LOWER(a.country)) > 0
                OR LOWER(a.iataCode) = LOWER(:keyword)
                OR LOWER(a.icaoCode) = LOWER(:keyword))
            """)
    Page<Airline> search(Collection<AirlineStatus> statuses, String keyword, Pageable pageable);
}
