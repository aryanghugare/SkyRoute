package com.aryan.skyroute.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The traveler gave up or Razorpay checkout reported an error. */
public record PaymentFailureRequest(
        @NotBlank(message = "Order id is required") @Size(max = 50) String razorpayOrderId,
        @Size(max = 300) String reason
) {
}
