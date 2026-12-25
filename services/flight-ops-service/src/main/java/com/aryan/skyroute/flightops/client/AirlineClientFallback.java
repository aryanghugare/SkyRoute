package com.aryan.skyroute.flightops.client;

import com.aryan.skyroute.common.remote.RemoteErrors;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Without airline data there is nothing useful to answer, so the request fails with a clear error. */
@Component
class AirlineClientFallback implements FallbackFactory<AirlineClient> {

    @Override
    public AirlineClient create(Throwable cause) {
        throw RemoteErrors.translate("airlines", cause);
    }
}
