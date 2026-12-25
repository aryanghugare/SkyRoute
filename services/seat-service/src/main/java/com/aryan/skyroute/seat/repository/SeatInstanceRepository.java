package com.aryan.skyroute.seat.repository;

import com.aryan.skyroute.common.enums.CabinClassType;
import com.aryan.skyroute.seat.model.SeatInstance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface SeatInstanceRepository extends JpaRepository<SeatInstance, Long> {

    List<SeatInstance> findByFlightInstanceIdOrderByRowNumberAscColumnLetterAsc(Long flightInstanceId);

    boolean existsByFlightInstanceIdAndCabinClass(Long flightInstanceId, CabinClassType cabinClass);

    /** Departures that have seats in these cabins, with how many of them are free. */
    @Query("""
            SELECT s.flightInstanceId AS flightInstanceId,
                   SUM(CASE WHEN s.status = com.aryan.skyroute.common.enums.SeatAvailabilityStatus.AVAILABLE
                            THEN 1 ELSE 0 END) AS free
            FROM SeatInstance s
            WHERE s.flightInstanceId IN :flightInstanceIds AND s.cabinClass IN :cabins
            GROUP BY s.flightInstanceId
            """)
    List<FreeSeats> countFree(Collection<Long> flightInstanceIds, Collection<CabinClassType> cabins);

    @Query("""
            SELECT DISTINCT s.flightInstanceId FROM SeatInstance s
            WHERE s.flightInstanceId IN :flightInstanceIds
              AND s.status IN (com.aryan.skyroute.common.enums.SeatAvailabilityStatus.HELD,
                               com.aryan.skyroute.common.enums.SeatAvailabilityStatus.BOOKED)
            """)
    Set<Long> findWithBookings(Collection<Long> flightInstanceIds);

    interface FreeSeats {
        Long getFlightInstanceId();

        Long getFree();
    }
}
