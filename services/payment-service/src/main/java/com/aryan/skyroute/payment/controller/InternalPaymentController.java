package com.aryan.skyroute.payment.controller;

import com.aryan.skyroute.common.dto.PaymentInitiateRequest;
import com.aryan.skyroute.common.dto.PaymentInitiateResponse;
import com.aryan.skyroute.payment.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** For booking-service, which knows the price and the owner. The gateway has no route here. */
@RestController
@RequestMapping("/internal/payments")
@RequiredArgsConstructor
public class InternalPaymentController {

    private final PaymentService payments;

    @PostMapping
    public PaymentInitiateResponse initiate(@Valid @RequestBody PaymentInitiateRequest request) {
        return payments.initiate(request);
    }
}
