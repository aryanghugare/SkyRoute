package com.aryan.skyroute.flightops.client;

import com.aryan.skyroute.common.remote.RemoteErrors;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
class LocationClientFallback implements FallbackFactory<LocationClient> {

    @Override
    public LocationClient create(Throwable cause) {
        throw RemoteErrors.translate("airports", cause);
    }
}
