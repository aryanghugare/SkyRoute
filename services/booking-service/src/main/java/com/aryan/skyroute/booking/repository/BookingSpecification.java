package com.aryan.skyroute.booking.repository;

import com.aryan.skyroute.booking.model.Booking;
import com.aryan.skyroute.booking.model.Passenger;
import com.aryan.skyroute.common.enums.BookingStatus;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Filters of the airline's booking list. */
public final class BookingSpecification {

    private BookingSpecification() {
    }

    /** search, status and flightInstanceId are optional. */
    public static Specification<Booking> ofAirline(Long airlineId, String search, BookingStatus status,
                                                   Long flightInstanceId) {
        return (booking, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            all.add(cb.equal(booking.get("airlineId"), airlineId));
            if (status != null) {
                all.add(cb.equal(booking.get("status"), status));
            }
            if (flightInstanceId != null) {
                all.add(cb.equal(booking.get("flightInstanceId"), flightInstanceId));
            }
            if (search != null && !search.isBlank()) {
                // % and _ would match anything, so they are searched for as normal characters.
                String text = "%" + search.trim().toLowerCase(Locale.ROOT).replaceAll("([\\\\%_])", "\\\\$1") + "%";
                Subquery<Long> named = query.subquery(Long.class);
                Root<Passenger> passenger = named.from(Passenger.class);
                named.select(passenger.get("booking").get("id")).where(
                        cb.equal(passenger.get("booking"), booking),
                        cb.like(cb.lower(cb.concat(cb.concat(passenger.get("firstName"), " "),
                                passenger.get("lastName"))), text, '\\'));
                all.add(cb.or(cb.like(cb.lower(booking.get("reference")), text, '\\'),
                        cb.like(cb.lower(booking.get("contactName")), text, '\\'),
                        cb.like(cb.lower(booking.get("contactEmail")), text, '\\'),
                        cb.like(booking.get("contactPhone"), text, '\\'),
                        cb.exists(named)));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
    }
}
