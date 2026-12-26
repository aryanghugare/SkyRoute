package com.aryan.skyroute.booking.client;

import com.aryan.skyroute.common.remote.RemoteErrors;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
class PricingClientFallback implements FallbackFactory<PricingClient> {

    @Override
    public PricingClient create(Throwable cause) {
        throw RemoteErrors.translate("prices", cause);
    }
}
