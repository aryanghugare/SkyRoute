package com.aryan.skyroute.booking.repository;

import com.aryan.skyroute.booking.model.Ticket;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Reads load passenger and booking in the same query, since every response shows them. */
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @EntityGraph(attributePaths = {"passenger", "passenger.booking"})
    Optional<Ticket> findByTicketNumber(String ticketNumber);
}
