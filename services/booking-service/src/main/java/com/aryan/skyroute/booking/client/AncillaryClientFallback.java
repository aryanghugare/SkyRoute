package com.aryan.skyroute.booking.client;

import com.aryan.skyroute.common.remote.RemoteErrors;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
class AncillaryClientFallback implements FallbackFactory<AncillaryClient> {

    @Override
    public AncillaryClient create(Throwable cause) {
        throw RemoteErrors.translate("meals and extras", cause);
    }
}
