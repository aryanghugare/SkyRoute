package com.aryan.skyroute.gateway.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Errors raised by the gateway itself, in the same JSON format the services use.
 * Error responses coming from a service are passed through unchanged.
 */
@RestController
@RestControllerAdvice
public class GatewayErrors {

    /** Where a circuit breaker sends the request when a service is down, too slow or its circuit is open. */
    @RequestMapping("/fallback")
    public ResponseEntity<Map<String, Object>> fallback(HttpServletRequest request) {
        return build(HttpStatus.SERVICE_UNAVAILABLE,
                "This service is temporarily unavailable. Please try again in a moment.", request);
    }

    /** Thrown by the auth filters: 401 and 403. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleStatus(ResponseStatusException ex, HttpServletRequest request) {
        return build(HttpStatus.valueOf(ex.getStatusCode().value()), ex.getReason(), request);
    }

    /** No route for this path. */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleUnknownPath(HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "No such endpoint", request);
    }

    /** Redis is down during logout. */
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, Object>> handleRedis(DataAccessException ex, HttpServletRequest request) {
        return build(HttpStatus.SERVICE_UNAVAILABLE, "Could not log out right now. Please try again.", request);
    }

    private static ResponseEntity<Map<String, Object>> build(HttpStatus status, String message,
                                                             HttpServletRequest request) {
        // After a forward to /fallback, report the path the client asked for.
        Object original = request.getAttribute(RequestDispatcher.FORWARD_REQUEST_URI);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        body.put("path", original != null ? original : request.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }
}
