package com.aryan.skyroute.ancillary.client;

import com.aryan.skyroute.common.remote.RemoteErrors;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
class SeatClientFallback implements FallbackFactory<SeatClient> {

    @Override
    public SeatClient create(Throwable cause) {
        throw RemoteErrors.translate("cabins", cause);
    }
}
