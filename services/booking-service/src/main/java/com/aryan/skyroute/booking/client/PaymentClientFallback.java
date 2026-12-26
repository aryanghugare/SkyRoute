package com.aryan.skyroute.booking.client;

import com.aryan.skyroute.common.remote.RemoteErrors;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
class PaymentClientFallback implements FallbackFactory<PaymentClient> {

    @Override
    public PaymentClient create(Throwable cause) {
        throw RemoteErrors.translate("payments", cause);
    }
}
