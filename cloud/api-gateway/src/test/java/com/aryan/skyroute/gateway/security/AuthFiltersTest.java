package com.aryan.skyroute.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.function.ServerRequest;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthFiltersTest {

    private static final String SECRET = "a-test-secret-that-is-longer-than-32-bytes";

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    private final AuthFilters filters = new AuthFilters(new JwtService(SECRET), new TokenBlacklist(redis));

    private static String token(String role, long expiresInMs, String secret) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder().id("token-1").subject("42").claim("email", "a@example.com").claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + expiresInMs)).signWith(key).compact();
    }

    private static String valid(String role) {
        return "Bearer " + token(role, 60_000, SECRET);
    }

    private static ServerRequest request(String authorization) {
        MockHttpServletRequest servlet = new MockHttpServletRequest("GET", "/api/bookings");
        servlet.addHeader(AuthFilters.USER_ID, "1");
        servlet.addHeader(AuthFilters.USER_ROLE, "ROLE_SYSTEM_ADMIN");
        if (authorization != null) {
            servlet.addHeader("Authorization", authorization);
        }
        return ServerRequest.create(servlet, List.of());
    }

    private static void assertStatus(int status, Runnable call) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(ResponseStatusException.class,
                e -> assertThat(e.getStatusCode().value()).isEqualTo(status));
    }

    @Test
    void spoofedIdentityIsReplacedByTheOneInTheToken() {
        ServerRequest stripped = filters.stripIdentityHeaders(request(valid("ROLE_CUSTOMER")));
        assertThat(stripped.headers().header(AuthFilters.USER_ROLE)).isEmpty();

        ServerRequest out = filters.authenticate(stripped);
        assertThat(out.headers().header(AuthFilters.USER_ID)).containsExactly("42");
        assertThat(out.headers().header(AuthFilters.USER_EMAIL)).containsExactly("a@example.com");
        assertThat(out.headers().header(AuthFilters.USER_ROLE)).containsExactly("ROLE_CUSTOMER");
    }

    @Test
    void missingMalformedExpiredAndForgedTokensAre401() {
        assertStatus(401, () -> filters.authenticate(request(null)));
        assertStatus(401, () -> filters.authenticate(request("Basic abc")));
        assertStatus(401, () -> filters.authenticate(request("Bearer not.a.jwt")));
        assertStatus(401, () -> filters.authenticate(request("Bearer " + token("ROLE_CUSTOMER", -1_000, SECRET))));
        assertStatus(401, () -> filters.authenticate(request(
                "Bearer " + token("ROLE_SYSTEM_ADMIN", 60_000, "another-secret-that-is-longer-than-32-bytes"))));
    }

    @Test
    void revokedTokenIs401ButARedisOutageDoesNotLockUsersOut() {
        when(redis.hasKey("auth:revoked:token-1")).thenReturn(true);
        assertStatus(401, () -> filters.authenticate(request(valid("ROLE_CUSTOMER"))));

        when(redis.hasKey(anyString())).thenThrow(new RedisConnectionFailureException("down"));
        assertThat(filters.requireValidToken(valid("ROLE_CUSTOMER")).userId()).isEqualTo(42L);
    }

    @Test
    void onlySystemAdminsPassTheAdminFilter() {
        ServerRequest owner = filters.authenticate(filters.stripIdentityHeaders(request(valid("ROLE_AIRLINE_OWNER"))));
        ServerRequest admin = filters.authenticate(filters.stripIdentityHeaders(request(valid("ROLE_SYSTEM_ADMIN"))));

        assertStatus(403, () -> filters.requireSystemAdmin(owner));
        assertThat(filters.requireSystemAdmin(admin)).isSameAs(admin);
    }

    @Test
    void shortSecretFailsAtStartup() {
        assertThatThrownBy(() -> new JwtService("too-short")).isInstanceOf(IllegalStateException.class);
    }
}
