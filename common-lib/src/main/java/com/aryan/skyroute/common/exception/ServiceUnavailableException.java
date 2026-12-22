package com.aryan.skyroute.common.exception;

import org.springframework.http.HttpStatus;

/** 503: a service we depend on is down or too slow. */
public class ServiceUnavailableException extends SkyRouteException {

    public ServiceUnavailableException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
