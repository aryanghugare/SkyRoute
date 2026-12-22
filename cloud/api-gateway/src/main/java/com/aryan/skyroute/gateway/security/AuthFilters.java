package com.aryan.skyroute.gateway.security;

import com.aryan.skyroute.gateway.security.JwtService.VerifiedToken;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.function.ServerRequest;

/**
 * Filters used by the routes. Services trust the X-User-* headers, so the gateway must be the only
 * one that sets them: it first removes whatever the client sent, then adds the verified values.
 */
@Component
public class AuthFilters {

    public static final String USER_ID = "X-User-Id";
    public static final String USER_EMAIL = "X-User-Email";
    public static final String USER_ROLE = "X-User-Role";
    private static final String SYSTEM_ADMIN = "ROLE_SYSTEM_ADMIN";
    private static final String BEARER = "Bearer ";

    private final JwtService jwt;
    private final TokenBlacklist blacklist;

    public AuthFilters(JwtService jwt, TokenBlacklist blacklist) {
        this.jwt = jwt;
        this.blacklist = blacklist;
    }

    public ServerRequest stripIdentityHeaders(ServerRequest request) {
        return ServerRequest.from(request)
                .headers(h -> {
                    h.remove(USER_ID);
                    h.remove(USER_EMAIL);
                    h.remove(USER_ROLE);
                })
                .build();
    }

    public ServerRequest authenticate(ServerRequest request) {
        VerifiedToken token = requireValidToken(request.headers().firstHeader(HttpHeaders.AUTHORIZATION));
        return ServerRequest.from(request)
                .header(USER_ID, String.valueOf(token.userId()))
                .header(USER_EMAIL, token.email())
                .header(USER_ROLE, token.role())
                .build();
    }

    /** Runs after authenticate(), so the role comes from the verified token. */
    public ServerRequest requireSystemAdmin(ServerRequest request) {
        if (!SYSTEM_ADMIN.equals(request.headers().firstHeader(USER_ROLE))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "System admin access required");
        }
        return request;
    }

    /** The token from an Authorization header, or a 401 if it is missing, invalid, expired or revoked. */
    public VerifiedToken requireValidToken(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }
        VerifiedToken token = jwt.verify(authorization.substring(BEARER.length()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired token"));
        if (blacklist.isRevoked(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "You have been logged out");
        }
        return token;
    }
}
