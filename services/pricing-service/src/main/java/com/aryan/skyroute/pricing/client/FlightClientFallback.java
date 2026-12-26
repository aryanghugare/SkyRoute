package com.aryan.skyroute.pricing.client;

import com.aryan.skyroute.common.remote.RemoteErrors;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
class FlightClientFallback implements FallbackFactory<FlightClient> {

    @Override
    public FlightClient create(Throwable cause) {
        throw RemoteErrors.translate("flights", cause);
    }
}
