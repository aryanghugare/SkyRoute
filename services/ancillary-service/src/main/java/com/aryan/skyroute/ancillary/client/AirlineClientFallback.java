package com.aryan.skyroute.ancillary.client;

import com.aryan.skyroute.common.remote.RemoteErrors;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Ownership cannot be checked without airline data, so the request fails with a clear error. */
@Component
class AirlineClientFallback implements FallbackFactory<AirlineClient> {

    @Override
    public AirlineClient create(Throwable cause) {
        throw RemoteErrors.translate("airlines", cause);
    }
}
