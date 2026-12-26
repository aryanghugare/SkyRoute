package com.aryan.skyroute.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** What Razorpay checkout hands to the browser after a payment. */
public record PaymentVerifyRequest(
        @NotBlank(message = "Order id is required") @Size(max = 50) String razorpayOrderId,
        @NotBlank(message = "Payment id is required") @Size(max = 50) String razorpayPaymentId,
        @NotBlank(message = "Signature is required") @Size(max = 200) String razorpaySignature
) {
}
