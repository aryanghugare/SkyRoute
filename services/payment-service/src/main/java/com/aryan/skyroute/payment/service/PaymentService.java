package com.aryan.skyroute.payment.service;

import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.dto.PaymentInitiateRequest;
import com.aryan.skyroute.common.dto.PaymentInitiateResponse;
import com.aryan.skyroute.common.enums.PaymentStatus;
import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.common.event.PaymentCompletedEvent;
import com.aryan.skyroute.common.event.PaymentFailedEvent;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.PaymentException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.payment.config.RazorpaySettings;
import com.aryan.skyroute.payment.dto.PaymentFailureRequest;
import com.aryan.skyroute.payment.dto.PaymentResponse;
import com.aryan.skyroute.payment.dto.PaymentVerifyRequest;
import com.aryan.skyroute.payment.gateway.RazorpayGateway;
import com.aryan.skyroute.payment.model.Payment;
import com.aryan.skyroute.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.UUID;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository payments;
    private final RazorpayGateway razorpay;
    private final RazorpaySettings settings;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    /** Opens the Razorpay order of a booking. Asking again returns the same order. */
    public PaymentInitiateResponse initiate(PaymentInitiateRequest request) {
        Payment payment = payments.findByBookingId(request.bookingId()).orElseGet(() -> open(request));
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            throw new ConflictException("This booking is already paid");
        }
        if (payment.getAmount().compareTo(request.amount()) != 0) {
            throw new ConflictException("This booking already has a payment over another amount");
        }
        return PaymentInitiateResponse.builder()
                .paymentId(payment.getId())
                .bookingId(payment.getBookingId())
                .razorpayOrderId(payment.getRazorpayOrderId())
                .keyId(settings.keyId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .build();
    }

    /** The call to Razorpay is outside a transaction, so no database connection waits for it. */
    private Payment open(PaymentInitiateRequest request) {
        Payment payment = new Payment();
        payment.setBookingId(request.bookingId());
        payment.setUserId(request.userId());
        payment.setAmount(request.amount());
        payment.setCurrency(request.currency());
        payment.setDescription(request.description());
        payment.setRazorpayOrderId(
                razorpay.createOrder(request.amount(), request.currency(), "booking-" + request.bookingId()));
        try {
            return payments.save(payment);
        } catch (DataIntegrityViolationException e) {
            // A double click: the other request was faster. Its order counts, this one is never paid.
            return payments.findByBookingId(request.bookingId()).orElseThrow(() -> e);
        }
    }

    /**
     * Marks the payment as paid if Razorpay's signature is right. Safe to call again. Also accepted
     * after a failed attempt: the money has arrived, whatever was reported before.
     */
    public PaymentResponse verify(CurrentUser user, PaymentVerifyRequest request) {
        return change(user, request.razorpayOrderId(), payment -> {
            if (!razorpay.isSignatureValid(payment.getRazorpayOrderId(), request.razorpayPaymentId(),
                    request.razorpaySignature())) {
                throw new PaymentException("The payment could not be verified");
            }
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                return;
            }
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setRazorpayPaymentId(request.razorpayPaymentId());
            payment.setFailureReason(null);
            payment.setPaidAt(Instant.now());
            events.publishEvent(PaymentCompletedEvent.builder()
                    .eventId(UUID.randomUUID().toString())
                    .paymentId(payment.getId())
                    .bookingId(payment.getBookingId())
                    .userId(payment.getUserId())
                    .amount(payment.getAmount())
                    .currency(payment.getCurrency())
                    .razorpayPaymentId(payment.getRazorpayPaymentId())
                    .paidAt(payment.getPaidAt())
                    .build());
        });
    }

    /** Ends the booking right away instead of keeping its seats until it expires. */
    public PaymentResponse fail(CurrentUser user, PaymentFailureRequest request) {
        return change(user, request.razorpayOrderId(), payment -> {
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                throw new ConflictException("This booking is already paid");
            }
            if (payment.getStatus() == PaymentStatus.FAILED) {
                return;
            }
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(request.reason());
            events.publishEvent(PaymentFailedEvent.builder()
                    .eventId(UUID.randomUUID().toString())
                    .paymentId(payment.getId())
                    .bookingId(payment.getBookingId())
                    .userId(payment.getUserId())
                    .reason(payment.getFailureReason())
                    .failedAt(Instant.now())
                    .build());
        });
    }

    public PaymentResponse getByBooking(CurrentUser user, Long bookingId) {
        return toResponse(payments.findByBookingId(bookingId)
                .filter(p -> isAdmin(user) || p.getUserId().equals(user.id()))
                .orElseThrow(() -> new ResourceNotFoundException("Booking " + bookingId + " has no payment")));
    }

    /** The caller's own payments; a system admin sees all. Newest first. */
    public PageResponse<PaymentResponse> list(CurrentUser user, int page, int size) {
        PageRequest request = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return PageResponse.from(isAdmin(user) ? payments.findAll(request) : payments.findByUserId(user.id(), request),
                PaymentService::toResponse);
    }

    private PaymentResponse change(CurrentUser user, String orderId, Consumer<Payment> change) {
        try {
            return transaction.execute(tx -> {
                Payment payment = payments.findByRazorpayOrderId(orderId)
                        .filter(p -> p.getUserId().equals(user.id()))
                        .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
                change.accept(payment);
                return toResponse(payments.saveAndFlush(payment));
            });
        } catch (OptimisticLockingFailureException e) {
            throw new ConflictException("This payment is being processed. Please look at your booking in a moment.");
        } catch (DataIntegrityViolationException e) {
            throw new PaymentException("This Razorpay payment was already used for another booking");
        }
    }

    private static boolean isAdmin(CurrentUser user) {
        return user.role() == UserRole.ROLE_SYSTEM_ADMIN;
    }

    private static PaymentResponse toResponse(Payment p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .bookingId(p.getBookingId())
                .amount(p.getAmount())
                .currency(p.getCurrency())
                .description(p.getDescription())
                .status(p.getStatus())
                .razorpayOrderId(p.getRazorpayOrderId())
                .razorpayPaymentId(p.getRazorpayPaymentId())
                .failureReason(p.getFailureReason())
                .createdAt(p.getCreatedAt())
                .paidAt(p.getPaidAt())
                .build();
    }
}
