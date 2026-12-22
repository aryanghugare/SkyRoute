package com.aryan.skyroute.common.exception;

import org.springframework.http.HttpStatus;

/** 402: the payment was refused or could not be verified. */
public class PaymentException extends SkyRouteException {

    public PaymentException(String message) {
        super(HttpStatus.PAYMENT_REQUIRED, message);
    }
}
