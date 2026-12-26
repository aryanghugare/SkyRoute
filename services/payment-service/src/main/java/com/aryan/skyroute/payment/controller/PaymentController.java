package com.aryan.skyroute.payment.controller;

import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.payment.dto.PaymentFailureRequest;
import com.aryan.skyroute.payment.dto.PaymentResponse;
import com.aryan.skyroute.payment.dto.PaymentVerifyRequest;
import com.aryan.skyroute.payment.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** A payment is started through POST /api/bookings/{id}/payment; this is what follows. */
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService payments;

    @PostMapping("/verify")
    public ApiResponse<PaymentResponse> verify(@AuthenticationPrincipal CurrentUser user,
                                               @Valid @RequestBody PaymentVerifyRequest request) {
        return ApiResponse.ok("Payment received", payments.verify(user, request));
    }

    @PostMapping("/failure")
    public ApiResponse<PaymentResponse> fail(@AuthenticationPrincipal CurrentUser user,
                                             @Valid @RequestBody PaymentFailureRequest request) {
        return ApiResponse.ok("Payment marked as failed", payments.fail(user, request));
    }

    /** The caller's own payments; a system admin sees all. */
    @GetMapping
    public ApiResponse<PageResponse<PaymentResponse>> list(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(payments.list(user, page, size));
    }

    @GetMapping("/booking/{bookingId}")
    public ApiResponse<PaymentResponse> getByBooking(@AuthenticationPrincipal CurrentUser user,
                                                     @PathVariable Long bookingId) {
        return ApiResponse.ok(payments.getByBooking(user, bookingId));
    }
}
