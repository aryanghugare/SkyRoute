package com.aryan.skyroute.common.exception;

import org.springframework.http.HttpStatus;

/** 404: no such record. */
public class ResourceNotFoundException extends SkyRouteException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
