package com.aryan.skyroute.payment.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** From config-repo/payment-service.yml. The secret only ever comes from the environment. */
@ConfigurationProperties("skyroute.razorpay")
public record RazorpaySettings(String keyId, String keySecret, String baseUrl) {

    public boolean isComplete() {
        return keyId != null && !keyId.isBlank() && keySecret != null && !keySecret.isBlank();
    }

    /** Without the secret, so it cannot end up in a log. */
    @Override
    public String toString() {
        return "RazorpaySettings[keyId=" + keyId + ", baseUrl=" + baseUrl + "]";
    }
}
