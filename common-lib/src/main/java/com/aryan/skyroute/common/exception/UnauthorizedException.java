package com.aryan.skyroute.common.exception;

import org.springframework.http.HttpStatus;

/** 401: wrong or missing credentials. */
public class UnauthorizedException extends SkyRouteException {

    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
