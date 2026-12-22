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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {

    /** BCrypt only looks at the first 72 bytes, so a longer password would be silently cut. */
    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder encoder, TokenService tokens) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
        this.dummyHash = encoder.encode("no-such-user");
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        if (request.role() == UserRole.ROLE_SYSTEM_ADMIN) {
            throw new BadRequestException("You can sign up as a customer or an airline owner");
        }
        if (tooLong(request.password())) {
            throw new BadRequestException("Password is too long");
        }
        String email = normalize(request.email());
        if (users.existsByEmail(email)) {
            throw new ConflictException("This email is already registered");
        }
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(request.password()));
        user.setPhone(request.phone());
        user.setRole(request.role());
        user.setLastLoginAt(Instant.now());
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // Two sign-ups with the same email at the same moment: the unique constraint decides.
            throw new ConflictException("This email is already registered");
        }
        return respond(user);
    }

    /**
     * One message for "unknown email" and "wrong password", and a hash check in both cases so the
     * response time is the same too. Otherwise login would reveal who has an account.
     */
    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmail(normalize(request.email())).orElse(null);
        String hash = user != null ? user.getPasswordHash() : dummyHash;
        boolean matches = !tooLong(request.password()) && encoder.matches(request.password(), hash);
        if (user == null || !matches) {
            throw new UnauthorizedException("Wrong email or password");
        }
        user.setLastLoginAt(Instant.now());
        return respond(user);
    }

    static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean tooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;
    }

    private AuthResponse respond(User user) {
        TokenService.IssuedToken token = tokens.issue(user);
        return new AuthResponse(token.value(), token.expiresAt(), UserService.toResponse(user));
    }
}
