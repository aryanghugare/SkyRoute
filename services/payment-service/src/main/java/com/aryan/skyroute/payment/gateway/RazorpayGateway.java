package com.aryan.skyroute.payment.gateway;

import com.aryan.skyroute.common.exception.ServiceUnavailableException;
import com.aryan.skyroute.payment.config.RazorpaySettings;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * The two things SkyRoute needs from Razorpay: open an order, and check that a payment result really
 * comes from Razorpay.
 */
@Slf4j
@Component
public class RazorpayGateway {

    private static final String HMAC = "HmacSHA256";

    private final RazorpaySettings settings;
    private final RestClient http;

    public RazorpayGateway(RazorpaySettings settings) {
        this.settings = settings;
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build());
        // booking-service waits 3 seconds for the answer, so give up a little earlier.
        requests.setReadTimeout(Duration.ofMillis(2500));
        this.http = RestClient.builder()
                .baseUrl(settings.baseUrl())
                // Buffered: sends the body with its length instead of in chunks.
                .requestFactory(new BufferingClientHttpRequestFactory(requests))
                .defaultHeaders(headers -> headers.setBasicAuth(settings.keyId(), settings.keySecret()))
                .build();
        if (!settings.isComplete()) {
            log.warn("RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET are not set: payments cannot be started");
        }
    }

    /** Returns the order id. A payment for the order is captured automatically. */
    public String createOrder(BigDecimal amount, String currency, String receipt) {
        if (!settings.isComplete()) {
            throw new ServiceUnavailableException("Payments are not set up yet");
        }
        try {
            Order order = http.post().uri("/v1/orders").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("amount", toSubunits(amount), "currency", currency, "receipt", receipt,
                            "payment_capture", 1))
                    .retrieve().body(Order.class);
            if (order == null || order.id() == null) {
                throw new RestClientException("The answer contains no order id");
            }
            return order.id();
        } catch (RestClientException e) {
            log.error("Razorpay order for {} failed: {}", receipt, e.getMessage());
            throw new ServiceUnavailableException(
                    "The payment provider is not available. Please try again in a moment.");
        }
    }

    /**
     * Razorpay signs "order id|payment id" with the secret that only it and SkyRoute know. Without this
     * check anyone could claim to have paid.
     */
    public boolean isSignatureValid(String orderId, String paymentId, String signature) {
        if (!settings.isComplete()) {
            return false;
        }
        byte[] expected = sign(orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8);
        // Takes the same time wherever the first difference is, so the signature cannot be guessed bit by bit.
        return MessageDigest.isEqual(expected, signature.getBytes(StandardCharsets.UTF_8));
    }

    private String sign(String text) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(settings.keySecret().getBytes(StandardCharsets.UTF_8), HMAC));
            return HexFormat.of().formatHex(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Razorpay counts in paise: 4669.20 becomes 466920. Fails instead of rounding. */
    static long toSubunits(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }

    private record Order(String id) {
    }
}
