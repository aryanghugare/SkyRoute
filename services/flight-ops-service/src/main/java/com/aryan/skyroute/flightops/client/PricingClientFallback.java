package com.aryan.skyroute.flightops.client;

import com.aryan.skyroute.common.remote.RemoteErrors;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** The search catches this and shows flights without prices. */
@Component
class PricingClientFallback implements FallbackFactory<PricingClient> {

    @Override
    public PricingClient create(Throwable cause) {
        throw RemoteErrors.translate("prices", cause);
    }
}
