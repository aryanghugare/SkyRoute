package com.aryan.skyroute.payment.service;

import com.aryan.skyroute.common.dto.PaymentInitiateRequest;
import com.aryan.skyroute.common.enums.PaymentStatus;
import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.common.event.PaymentCompletedEvent;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.PaymentException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.security.CurrentUser;
import com.aryan.skyroute.payment.config.RazorpaySettings;
import com.aryan.skyroute.payment.dto.PaymentFailureRequest;
import com.aryan.skyroute.payment.dto.PaymentVerifyRequest;
import com.aryan.skyroute.payment.gateway.RazorpayGateway;
import com.aryan.skyroute.payment.model.Payment;
import com.aryan.skyroute.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentServiceTest {

    private static final CurrentUser TRAVELER = new CurrentUser(20L, "t@example.com", UserRole.ROLE_CUSTOMER);
    private static final PaymentVerifyRequest PAID = new PaymentVerifyRequest("order_1", "pay_1", "good");

    private final PaymentRepository repository = mock(PaymentRepository.class);
    private final RazorpayGateway razorpay = mock(RazorpayGateway.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final PaymentService service = new PaymentService(repository, razorpay,
            new RazorpaySettings("rzp_test_x", "secret", ""), events,
            new TransactionTemplate(mock(PlatformTransactionManager.class)));

    @BeforeEach
    void razorpayAcceptsTheGoodSignature() {
        when(razorpay.createOrder(any(), any(), any())).thenReturn("order_1");
        when(razorpay.isSignatureValid("order_1", "pay_1", "good")).thenReturn(true);
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    private Payment payment(PaymentStatus status) {
        Payment payment = new Payment();
        payment.setId(1L);
        payment.setBookingId(5L);
        payment.setUserId(20L);
        payment.setAmount(new BigDecimal("4669.20"));
        payment.setCurrency("INR");
        payment.setRazorpayOrderId("order_1");
        payment.setStatus(status);
        when(repository.findByBookingId(5L)).thenReturn(Optional.of(payment));
        when(repository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));
        return payment;
    }

    private static PaymentInitiateRequest request(String amount) {
        return new PaymentInitiateRequest(5L, 20L, new BigDecimal(amount), "INR", "Booking K7QX2M");
    }

    @Test
    void opensOneOrderPerBooking() {
        assertThat(service.initiate(request("4669.20")).razorpayOrderId()).isEqualTo("order_1");
        payment(PaymentStatus.PENDING);
        assertThat(service.initiate(request("4669.2")).razorpayOrderId()).isEqualTo("order_1");

        verify(razorpay, times(1)).createOrder(any(), any(), any());
    }

    @Test
    void aPaidBookingCannotBePaidAgain() {
        payment(PaymentStatus.SUCCESS);

        assertThatThrownBy(() -> service.initiate(request("4669.20"))).isInstanceOf(ConflictException.class);
    }

    @Test
    void verifyingTwiceSendsOneEvent() {
        payment(PaymentStatus.PENDING);

        assertThat(service.verify(TRAVELER, PAID).status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(service.verify(TRAVELER, PAID).status()).isEqualTo(PaymentStatus.SUCCESS);

        verify(events, times(1)).publishEvent(any(PaymentCompletedEvent.class));
    }

    @Test
    void aForgedSignatureChangesNothing() {
        Payment payment = payment(PaymentStatus.PENDING);

        assertThatThrownBy(() -> service.verify(TRAVELER, new PaymentVerifyRequest("order_1", "pay_1", "forged")))
                .isInstanceOf(PaymentException.class);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        verify(events, never()).publishEvent(any(PaymentCompletedEvent.class));
    }

    @Test
    void someoneElsesPaymentLooksLikeItDoesNotExist() {
        payment(PaymentStatus.PENDING);
        CurrentUser stranger = new CurrentUser(21L, "x@example.com", UserRole.ROLE_CUSTOMER);

        assertThatThrownBy(() -> service.verify(stranger, PAID)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.getByBooking(stranger, 5L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void moneyThatArrivesAfterAFailedAttemptCounts() {
        payment(PaymentStatus.PENDING);
        PaymentFailureRequest failure = new PaymentFailureRequest("order_1", "Card declined");

        assertThat(service.fail(TRAVELER, failure).status()).isEqualTo(PaymentStatus.FAILED);
        assertThat(service.verify(TRAVELER, PAID).failureReason()).isNull();
        assertThatThrownBy(() -> service.fail(TRAVELER, failure)).isInstanceOf(ConflictException.class);
    }
}
