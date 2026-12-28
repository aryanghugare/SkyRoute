package com.aryan.skyroute.booking.repository;

import com.aryan.skyroute.booking.model.AuditAction;
import com.aryan.skyroute.booking.model.AuditEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;

/** Can add and read, on purpose nothing else: an audit log that can be edited proves nothing. */
public interface AuditRepository extends Repository<AuditEntry, Long> {

    AuditEntry save(AuditEntry entry);

    List<AuditEntry> findByBookingIdOrderById(Long bookingId);

    /** Newest first; action is optional. */
    @Query("""
            SELECT a FROM AuditEntry a
            WHERE a.airlineId = :airlineId AND (:action IS NULL OR a.action = :action)
            ORDER BY a.id DESC
            """)
    Page<AuditEntry> findOfAirline(Long airlineId, AuditAction action, Pageable pageable);
}
