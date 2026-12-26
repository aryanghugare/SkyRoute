package com.aryan.skyroute.common.remote;

import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.exception.ServiceUnavailableException;
import com.aryan.skyroute.common.exception.SkyRouteException;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Turns a failed Feign call into one of our exceptions, for use in a FallbackFactory:
 * "not found" and "conflict" keep their status and the other service's message, everything else (down, too slow,
 * circuit open) is a 503.
 */
@Slf4j
public final class RemoteErrors {

    private static final JsonMapper JSON = new JsonMapper();

    private RemoteErrors() {
    }

    public static SkyRouteException translate(String service, Throwable cause) {
        if (cause instanceof FeignException.NotFound notFound) {
            return new ResourceNotFoundException(messageOf(notFound, "Not found"));
        }
        if (cause instanceof FeignException.Conflict conflict) {
            return new ConflictException(messageOf(conflict, "Conflict"));
        }
        log.warn("Call to {} failed: {}", service, cause.toString());
        return new ServiceUnavailableException(
                "Part of SkyRoute (" + service + ") is not available right now. Please try again in a moment.");
    }

    private static String messageOf(FeignException e, String otherwise) {
        try {
            String message = JSON.readTree(e.contentUTF8()).path("message").asString("");
            return message.isEmpty() ? otherwise : message;
        } catch (JacksonException notOurFormat) {
            return otherwise;
        }
    }
}
