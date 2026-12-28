package com.aryan.skyroute.gateway.web;

import com.aryan.skyroute.gateway.security.AuthFilters;
import com.aryan.skyroute.gateway.security.TokenBlacklist;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Logout is handled here, not in user-service, because the gateway is what checks tokens. */
@RestController
public class LogoutController {

    private final AuthFilters auth;
    private final TokenBlacklist blacklist;

    public LogoutController(AuthFilters auth, TokenBlacklist blacklist) {
        this.auth = auth;
        this.blacklist = blacklist;
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                       String authorization) {
        blacklist.revoke(auth.requireValidToken(authorization));
    }
}
