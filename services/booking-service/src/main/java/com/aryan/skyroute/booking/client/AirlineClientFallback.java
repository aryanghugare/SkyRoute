package com.aryan.skyroute.booking.client;

import com.aryan.skyroute.common.remote.RemoteErrors;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
class AirlineClientFallback implements FallbackFactory<AirlineClient> {

    @Override
    public AirlineClient create(Throwable cause) {
        throw RemoteErrors.translate("airlines", cause);
    }
}
