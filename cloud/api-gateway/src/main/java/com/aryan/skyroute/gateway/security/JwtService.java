package com.aryan.skyroute.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;

/**
 * Verifies the JWTs that user-service issues (both sides share the HS256 secret).
 * Claims: jti = token id, sub = user id, email, role, exp.
 */
@Component
public class JwtService {

    private final SecretKey key;

    public JwtService(@Value("${skyroute.jwt.secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    /** Empty unless the signature is valid, the token has not expired and every claim is present. */
    public Optional<VerifiedToken> verify(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            String email = claims.get("email", String.class);
            String role = claims.get("role", String.class);
            if (claims.getId() == null || claims.getSubject() == null || claims.getExpiration() == null
                    || email == null || role == null) {
                return Optional.empty();
            }
            return Optional.of(new VerifiedToken(claims.getId(), Long.valueOf(claims.getSubject()), email, role,
                    claims.getExpiration().toInstant()));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public record VerifiedToken(String id, Long userId, String email, String role, Instant expiresAt) {
    }
}
