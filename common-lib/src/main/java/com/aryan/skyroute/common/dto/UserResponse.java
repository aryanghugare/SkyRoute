package com.aryan.skyroute.common.dto;

import com.aryan.skyroute.common.enums.UserRole;
import lombok.Builder;

import java.time.Instant;

/**
 * Public view of a user; never contains the password hash.
 */
@Builder
public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        UserRole role,
        Instant lastLoginAt,
        Instant createdAt
) {
}
