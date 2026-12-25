package com.aryan.skyroute.flightops.client;

import com.aryan.skyroute.common.remote.RemoteErrors;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Lists catch this and show departures without a seat count. */
@Component
class SeatClientFallback implements FallbackFactory<SeatClient> {

    @Override
    public SeatClient create(Throwable cause) {
        throw RemoteErrors.translate("seats", cause);
    }
}
