package com.aryan.skyroute.gateway.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Tokens revoked by logout. A JWT cannot be taken back once issued, so its id is remembered in Redis
 * until the token would have expired anyway. Only the id is stored, never the token itself.
 */
@Component
public class TokenBlacklist {

    private static final Logger log = LoggerFactory.getLogger(TokenBlacklist.class);
    private static final String PREFIX = "auth:revoked:";

    private final StringRedisTemplate redis;

    public TokenBlacklist(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** Throws if Redis is down: the user must not be told "logged out" when the token still works. */
    public void revoke(JwtService.VerifiedToken token) {
        Duration remaining = Duration.between(Instant.now(), token.expiresAt());
        if (remaining.isPositive()) {
            redis.opsForValue().set(PREFIX + token.id(), "1", remaining);
        }
    }

    /**
     * If Redis is down, tokens are accepted: otherwise a cache outage would lock every user out.
     * The cost is that a logged-out token works again during the outage, until it expires.
     */
    public boolean isRevoked(JwtService.VerifiedToken token) {
        try {
            return Boolean.TRUE.equals(redis.hasKey(PREFIX + token.id()));
        } catch (DataAccessException e) {
            log.warn("Redis unavailable, skipping the revoked-token check: {}", e.getMessage());
            return false;
        }
    }
}
