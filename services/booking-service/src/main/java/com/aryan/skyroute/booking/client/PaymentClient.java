package com.aryan.skyroute.booking.client;

import com.aryan.skyroute.common.dto.PaymentInitiateRequest;
import com.aryan.skyroute.common.dto.PaymentInitiateResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "payment-service", fallbackFactory = PaymentClientFallback.class)
public interface PaymentClient {

    /** Opens the Razorpay order, or returns the one the booking already has. */
    @PostMapping("/internal/payments")
    PaymentInitiateResponse initiate(@RequestBody PaymentInitiateRequest request);
}
