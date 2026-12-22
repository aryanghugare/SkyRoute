package com.aryan.skyroute.user.config;

import com.aryan.skyroute.common.enums.UserRole;
import com.aryan.skyroute.user.model.User;
import com.aryan.skyroute.user.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/** Creates the first system admin from ADMIN_EMAIL / ADMIN_PASSWORD, since nobody can sign up as one. */
@Slf4j
@Component
public class AdminSeeder implements ApplicationRunner {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;

    public AdminSeeder(UserRepository users, PasswordEncoder encoder,
                       @Value("${skyroute.admin.email:}") String email,
                       @Value("${skyroute.admin.password:}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isEmpty() || password.isEmpty() || users.existsByEmail(email)) {
            return;
        }
        User admin = new User();
        admin.setFullName("System Admin");
        admin.setEmail(email);
        admin.setPasswordHash(encoder.encode(password));
        admin.setRole(UserRole.ROLE_SYSTEM_ADMIN);
        users.save(admin);
        log.info("Created the first system admin");
    }
}
