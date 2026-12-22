package com.aryan.skyroute.common.security;

/**
 * Headers the gateway sets after verifying the JWT. The gateway removes any copy sent by the client,
 * so services must only be reachable through it.
 */
public final class IdentityHeaders {

    public static final String USER_ID = "X-User-Id";
    public static final String USER_EMAIL = "X-User-Email";
    public static final String USER_ROLE = "X-User-Role";

    private IdentityHeaders() {
    }
}
