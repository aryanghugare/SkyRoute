package com.aryan.skyroute.seat.repository;

import com.aryan.skyroute.seat.model.Seat;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    @Override
    @EntityGraph(attributePaths = "seatMap.cabinClass")
    Optional<Seat> findById(Long id);
}
