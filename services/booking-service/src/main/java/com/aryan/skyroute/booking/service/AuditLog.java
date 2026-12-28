package com.aryan.skyroute.booking.service;

import com.aryan.skyroute.booking.dto.AuditResponse;
import com.aryan.skyroute.booking.model.AuditAction;
import com.aryan.skyroute.booking.model.AuditEntry;
import com.aryan.skyroute.booking.model.Booking;
import com.aryan.skyroute.booking.repository.AuditRepository;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Who did what to a booking, and when. */
@Component
@RequiredArgsConstructor
class AuditLog {

    private final AuditRepository entries;

    /** actor is null when SkyRoute did it by itself. Refuses to run outside the transaction of the change. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Booking booking, AuditAction action, CurrentUser actor, String detail) {
        AuditEntry entry = new AuditEntry();
        entry.setBookingId(booking.getId());
        entry.setAirlineId(booking.getAirlineId());
        entry.setReference(booking.getReference());
        entry.setAction(action);
        if (actor != null) {
            entry.setActorId(actor.id());
            entry.setActorRole(actor.role());
        }
        entry.setDetail(detail == null || detail.length() <= AuditEntry.MAX_DETAIL
                ? detail : detail.substring(0, AuditEntry.MAX_DETAIL));
        entry.setCreatedAt(Instant.now());
        entries.save(entry);
    }

    public List<AuditResponse> ofBooking(Long bookingId) {
        return entries.findByBookingIdOrderById(bookingId).stream().map(AuditLog::toResponse).toList();
    }

    public PageResponse<AuditResponse> ofAirline(Long airlineId, AuditAction action, int page, int size) {
        return PageResponse.from(entries.findOfAirline(airlineId, action, PageRequest.of(page, size)),
                AuditLog::toResponse);
    }

    private static AuditResponse toResponse(AuditEntry e) {
        return AuditResponse.builder()
                .id(e.getId())
                .bookingId(e.getBookingId())
                .reference(e.getReference())
                .action(e.getAction())
                .actorId(e.getActorId())
                .actorRole(e.getActorRole())
                .detail(e.getDetail())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
