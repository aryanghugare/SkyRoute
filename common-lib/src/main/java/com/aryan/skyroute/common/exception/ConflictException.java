package com.aryan.skyroute.common.exception;

import org.springframework.http.HttpStatus;

/** 409: clashes with existing data (e.g. the seat is already booked). */
public class ConflictException extends SkyRouteException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
