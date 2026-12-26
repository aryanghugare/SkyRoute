package com.aryan.skyroute.payment.gateway;

import com.aryan.skyroute.common.exception.ServiceUnavailableException;
import com.aryan.skyroute.payment.config.RazorpaySettings;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RazorpayGatewayTest {

    private final RazorpayGateway gateway =
            new RazorpayGateway(new RazorpaySettings("rzp_test_x", "secret", "http://localhost:1"));

    /** Expected value from: printf 'order_1|pay_1' | openssl dgst -sha256 -hmac secret */
    @Test
    void acceptsOnlyTheSignatureOfThisOrderAndPayment() {
        String signature = "52115a0d3400de9e86aade1f1b6eba9e8974604f4e267a9e9a16633a4c8dd2cb";

        assertThat(gateway.isSignatureValid("order_1", "pay_1", signature)).isTrue();
        assertThat(gateway.isSignatureValid("order_1", "pay_2", signature)).isFalse();
        assertThat(gateway.isSignatureValid("order_2", "pay_1", signature)).isFalse();
        assertThat(gateway.isSignatureValid("order_1", "pay_1", "")).isFalse();
    }

    @Test
    void withoutASecretNothingIsAccepted() {
        RazorpayGateway unset = new RazorpayGateway(new RazorpaySettings("", "", "http://localhost:1"));

        assertThat(unset.isSignatureValid("order_1", "pay_1", "anything")).isFalse();
        assertThatThrownBy(() -> unset.createOrder(BigDecimal.TEN, "INR", "r"))
                .isInstanceOf(ServiceUnavailableException.class);
    }

    @Test
    void amountsAreSentInPaiseWithoutRounding() {
        assertThat(RazorpayGateway.toSubunits(new BigDecimal("4669.20"))).isEqualTo(466920);
        assertThatThrownBy(() -> RazorpayGateway.toSubunits(new BigDecimal("0.001")))
                .isInstanceOf(ArithmeticException.class);
    }

    @Test
    void anUnreachableProviderIsAClearError() {
        assertThatThrownBy(() -> gateway.createOrder(BigDecimal.TEN, "INR", "r"))
                .isInstanceOf(ServiceUnavailableException.class);
    }
}
