package com.aryan.skyroute.user.service;

import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.common.exception.ConflictException;
import com.aryan.skyroute.common.exception.UnauthorizedException;
import com.aryan.skyroute.user.dto.AuthResponse;
import com.aryan.skyroute.user.dto.LoginRequest;
import com.aryan.skyroute.user.dto.SignupRequest;
import com.aryan.skyroute.user.model.User;
import com.aryan.skyroute.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    // Long enough that jjwt would choose HS512 if the algorithm were not fixed
    private static final String SECRET = "a-test-secret-".repeat(6);

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final AuthService auth =
            new AuthService(users, encoder, new TokenService(SECRET, Duration.ofHours(12)));

    private static SignupRequest signup(String email, String password, UserRole role) {
        return new SignupRequest(" Asha Rao ", email, password, "+919876543210", role);
    }

    private void saveAssignsId() {
        when(users.saveAndFlush(any())).thenAnswer(call -> {
            User user = call.getArgument(0);
            user.setId(7L);
            return user;
        });
    }

    @Test
    void signupStoresAHashAndReturnsATokenForThatUser() {
        saveAssignsId();
        AuthResponse response = auth.signup(signup("  Asha@Example.com ", "secret-123", UserRole.ROLE_CUSTOMER));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("asha@example.com");
        assertThat(saved.getValue().getFullName()).isEqualTo("Asha Rao");
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("secret-123");
        assertThat(encoder.matches("secret-123", saved.getValue().getPasswordHash())).isTrue();

        var jws = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8))).build()
                .parseSignedClaims(response.token());
        Claims claims = jws.getPayload();
        assertThat(jws.getHeader().getAlgorithm()).isEqualTo("HS256");
        assertThat(claims.getId()).isNotBlank();
        assertThat(claims.getSubject()).isEqualTo("7");
        assertThat(claims.get("role")).isEqualTo("ROLE_CUSTOMER");
    }

    @Test
    void nobodyCanSignUpAsSystemAdmin() {
        assertThatThrownBy(() -> auth.signup(signup("a@example.com", "secret-123", UserRole.ROLE_SYSTEM_ADMIN)))
                .isInstanceOf(BadRequestException.class);
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void duplicateEmailIsAConflictEvenWhenTwoSignupsRace() {
        when(users.existsByEmail("a@example.com")).thenReturn(true, false);
        when(users.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("unique"));
        SignupRequest request = signup("a@example.com", "secret-123", UserRole.ROLE_CUSTOMER);

        assertThatThrownBy(() -> auth.signup(request)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> auth.signup(request)).isInstanceOf(ConflictException.class);
    }

    @Test
    void passwordsBcryptWouldCutAreRejected() {
        assertThatThrownBy(() -> auth.signup(signup("a@example.com", "x".repeat(73), UserRole.ROLE_CUSTOMER)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void loginIgnoresEmailCaseAndRecordsTheTime() {
        User user = existingUser();
        AuthResponse response = auth.login(new LoginRequest("ASHA@example.com", "secret-123"));

        assertThat(response.user().id()).isEqualTo(7L);
        assertThat(user.getLastLoginAt()).isNotNull();
    }

    @Test
    void unknownEmailAndWrongPasswordLookTheSame() {
        existingUser();
        for (LoginRequest bad : new LoginRequest[]{
                new LoginRequest("asha@example.com", "wrong-password"),
                new LoginRequest("asha@example.com", "x".repeat(100)),
                new LoginRequest("nobody@example.com", "secret-123")}) {
            assertThatThrownBy(() -> auth.login(bad))
                    .isInstanceOf(UnauthorizedException.class)
                    .hasMessage("Wrong email or password");
        }
    }

    private User existingUser() {
        User user = new User();
        user.setId(7L);
        user.setEmail("asha@example.com");
        user.setRole(UserRole.ROLE_CUSTOMER);
        user.setPasswordHash(encoder.encode("secret-123"));
        when(users.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
        return user;
    }
}
