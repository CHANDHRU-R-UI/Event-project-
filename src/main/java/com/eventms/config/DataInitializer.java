package com.eventms.config;

import com.eventms.entity.User;
import com.eventms.entity.enums.Role;
import com.eventms.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.SecureRandom;

/**
 * Safely creates the initial administrator account on startup if no admin exists yet.
 * Reads credentials from environment variables (APP_ADMIN_EMAIL / APP_ADMIN_PASSWORD)
 * or generates a secure random one-time bootstrap password in the console if omitted.
 */
@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%";

    @Bean
    public CommandLineRunner initAdminAccount(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.name:Event Admin}") String adminName,
            @Value("${app.admin.email:admin@eventms.local}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword) {

        return args -> {
            if (userRepository.existsByRole(Role.ROLE_ADMIN)) {
                return;
            }

            String rawPassword = adminPassword;
            boolean generated = false;
            if (rawPassword == null || rawPassword.isBlank()) {
                rawPassword = generateBootstrapPassword(16);
                generated = true;
            }

            User admin = new User(
                adminName.trim(),
                adminEmail.trim().toLowerCase(),
                passwordEncoder.encode(rawPassword),
                Role.ROLE_ADMIN
            );
            userRepository.save(admin);

            if (generated) {
                log.warn("=================================================================");
                log.warn("INITIAL ADMIN ACCOUNT CREATED (no APP_ADMIN_PASSWORD was set)");
                log.warn("Email   : {}", admin.getEmail());
                log.warn("Password: {}", rawPassword);
                log.warn("Save this password or set APP_ADMIN_PASSWORD before first run.");
                log.warn("=================================================================");
            } else {
                log.info("Initial admin account created for email: {}", admin.getEmail());
            }
        };
    }

    private String generateBootstrapPassword(int length) {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(PASSWORD_CHARS.charAt(random.nextInt(PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }
}

