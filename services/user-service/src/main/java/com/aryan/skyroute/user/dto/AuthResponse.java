package com.aryan.skyroute.user.dto;

import com.aryan.skyroute.common.dto.UserResponse;

import java.time.Instant;

public record AuthResponse(String token, Instant expiresAt, UserResponse user) {
}
