package com.aryan.skyroute.common.dto;

import lombok.Builder;

import java.math.BigDecimal;

/**
 * What the browser needs to open Razorpay checkout. keyId is the public key, not the secret.
 */
@Builder
public record PaymentInitiateResponse(
        Long paymentId,
        Long bookingId,
        String razorpayOrderId,
        String keyId,
        BigDecimal amount,
        String currency
) {
}
