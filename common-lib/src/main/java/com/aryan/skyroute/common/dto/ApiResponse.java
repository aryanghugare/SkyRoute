package com.aryan.skyroute.common.dto;

import java.time.Instant;

/**
 * JSON wrapper for successful responses from every service:
 * { "success": true, "message": "...", "data": { ... }, "timestamp": "..." }
 */
public record ApiResponse<T>(boolean success, String message, T data, Instant timestamp) {

    public static <T> ApiResponse<T> ok(T data) {
        return ok("OK", data);
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, Instant.now());
    }

    /** For actions with nothing to return, e.g. delete. */
    public static ApiResponse<Void> message(String message) {
        return ok(message, null);
    }
}
