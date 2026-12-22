package com.aryan.skyroute.common.exception;

import org.springframework.http.HttpStatus;

/** 400: the request is well-formed but breaks a business rule. */
public class BadRequestException extends SkyRouteException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
