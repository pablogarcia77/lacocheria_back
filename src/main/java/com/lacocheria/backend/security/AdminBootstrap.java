package com.lacocheria.backend.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    public AdminBootstrap(UserAccountRepository users, PasswordEncoder passwordEncoder,
            @Value("${APP_ADMIN_USERNAME:}") String username,
            @Value("${APP_ADMIN_PASSWORD:}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() != 0) {
            return;
        }
        if (username.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                    "APP_ADMIN_USERNAME and APP_ADMIN_PASSWORD are required when the user table is empty");
        }
        String normalizedUsername = username.trim();
        if (normalizedUsername.length() > 100) {
            throw new IllegalStateException("APP_ADMIN_USERNAME must be at most 100 characters");
        }
        users.save(new UserAccount(normalizedUsername, passwordEncoder.encode(password), UserRole.ADMINISTRADOR));
    }
}
