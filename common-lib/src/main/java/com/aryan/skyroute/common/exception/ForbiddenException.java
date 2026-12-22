package com.aryan.skyroute.common.exception;

import org.springframework.http.HttpStatus;

/** 403: logged in, but not allowed (e.g. another airline's flight). */
public class ForbiddenException extends SkyRouteException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
