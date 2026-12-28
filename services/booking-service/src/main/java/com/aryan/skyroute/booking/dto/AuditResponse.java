package com.aryan.skyroute.booking.dto;

import com.aryan.skyroute.booking.model.AuditAction;
import com.aryan.skyroute.common.enums.UserRole;
import lombok.Builder;

import java.time.Instant;

/** actorId and actorRole are empty when SkyRoute did it by itself. */
@Builder
public record AuditResponse(
        Long id,
        Long bookingId,
        String reference,
        AuditAction action,
        Long actorId,
        UserRole actorRole,
        String detail,
        Instant createdAt
) {
}
