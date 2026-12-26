package com.aryan.skyroute.common.remote;

import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.common.exception.ServiceUnavailableException;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RemoteErrorsTest {

    private static FeignException response(int status, String body) {
        Request request = Request.create(Request.HttpMethod.GET, "/x", Map.of(), null, StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("call", Response.builder().status(status).request(request)
                .body(body, StandardCharsets.UTF_8).build());
    }

    @Test
    void notFoundAndConflictKeepTheMessageAndEverythingElseIsUnavailable() {
        assertThat(RemoteErrors.translate("x", response(404, "{\"message\":\"Aircraft not found with id 5\"}")))
                .isInstanceOf(ResourceNotFoundException.class).hasMessage("Aircraft not found with id 5");
        assertThat(RemoteErrors.translate("x", response(404, "<html>")))
                .isInstanceOf(ResourceNotFoundException.class).hasMessage("Not found");
        assertThat(RemoteErrors.translate("x", response(409, "{\"message\":\"Already paid\"}")))
                .isInstanceOf(ConflictException.class).hasMessage("Already paid");
        assertThat(RemoteErrors.translate("x", response(500, "{}"))).isInstanceOf(ServiceUnavailableException.class);
        assertThat(RemoteErrors.translate("x", new RuntimeException()))
                .isInstanceOf(ServiceUnavailableException.class);
    }
}
