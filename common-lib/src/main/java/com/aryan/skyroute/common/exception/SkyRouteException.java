package com.aryan.skyroute.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class for expected (business) errors. Each subclass maps to one HTTP status, so services
 * just throw and GlobalExceptionHandler builds the response.
 */
public abstract class SkyRouteException extends RuntimeException {

    private final HttpStatus status;

    protected SkyRouteException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
