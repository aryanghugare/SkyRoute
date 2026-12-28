package com.aryan.skyroute.booking.controller;

import com.aryan.skyroute.booking.dto.AuditResponse;
import com.aryan.skyroute.booking.dto.BookingRequest;
import com.aryan.skyroute.booking.dto.BookingResponse;
import com.aryan.skyroute.booking.dto.BookingStatistics;
import com.aryan.skyroute.booking.dto.BookingSummary;
import com.aryan.skyroute.booking.model.AuditAction;
import com.aryan.skyroute.booking.service.BookingService;
import com.aryan.skyroute.booking.service.StatisticsService;
import com.aryan.skyroute.common.dto.ApiResponse;
import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.dto.PaymentInitiateResponse;
import com.aryan.skyroute.common.enums.BookingStatus;
import com.aryan.skyroute.common.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookings;
    private final StatisticsService statistics;

    /** Keeps the seats and calculates the price. The booking is confirmed once it is paid. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<BookingResponse> create(@AuthenticationPrincipal CurrentUser user,
                                               @Valid @RequestBody BookingRequest request) {
        return ApiResponse.ok("Booking created; please pay to confirm it", bookings.create(user, request));
    }

    /** Opens the Razorpay order. The app then shows checkout and calls POST /api/payments/verify. */
    @PostMapping("/{id}/payment")
    public ApiResponse<PaymentInitiateResponse> startPayment(@AuthenticationPrincipal CurrentUser user,
                                                             @PathVariable Long id) {
        return ApiResponse.ok(bookings.startPayment(user, id));
    }

    /** The caller's own bookings, newest first. */
    @GetMapping
    public ApiResponse<PageResponse<BookingSummary>> list(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(bookings.listOwn(user, status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<BookingResponse> get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(bookings.get(user, id));
    }

    @PatchMapping("/{id}/cancel")
    public ApiResponse<BookingResponse> cancel(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok("Booking cancelled", bookings.cancel(user, id));
    }

    /** Every change of the booking: what, when and by whom. */
    @GetMapping("/{id}/history")
    public ApiResponse<List<AuditResponse>> history(@AuthenticationPrincipal CurrentUser user,
                                                    @PathVariable Long id) {
        return ApiResponse.ok(bookings.history(user, id));
    }

    /** Bookings of the caller's airline. search looks in reference, contact and passenger names. */
    @GetMapping("/airline")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<PageResponse<BookingSummary>> listOfAirline(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Long flightInstanceId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(bookings.listOfAirline(user, search, status, flightInstanceId, page, size));
    }

    /** The audit log of the caller's airline, newest first, e.g. action=REFUND_DUE for open refunds. */
    @GetMapping("/airline/audit")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<PageResponse<AuditResponse>> audit(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam(required = false) AuditAction action,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(bookings.auditOfAirline(user, action, page, size));
    }

    @GetMapping("/airline/statistics")
    @PreAuthorize("hasRole('AIRLINE_OWNER')")
    public ApiResponse<BookingStatistics> statistics(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(statistics.ofAirline(user));
    }
}
