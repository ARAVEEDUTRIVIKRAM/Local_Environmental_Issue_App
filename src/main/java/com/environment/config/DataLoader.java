package com.environment.config;

import com.environment.model.Role;
import com.environment.model.User;
import com.environment.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Opt-in seed data for a disposable demo database. Never reset existing passwords. */
@Component
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
@RequiredArgsConstructor
public class DataLoader implements ApplicationRunner {
    private final UserRepository userRepo;
    private final PasswordEncoder encoder;

    @Value("${app.demo.password:}")
    private String demoPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (demoPassword.length() < 12) {
            throw new IllegalStateException("APP_DEMO_PASSWORD must contain at least 12 characters");
        }
        createIfMissing("admin", Role.ADMIN, "System Admin");
        createIfMissing("official", Role.OFFICIAL, "City Official");
        createIfMissing("citizen", Role.CITIZEN, "Citizen User");
        createIfMissing("user", Role.USER, "Demo User");
    }

    private void createIfMissing(String username, Role role, String fullName) {
        if (userRepo.findByUsername(username).isPresent()) {
            return;
        }
        userRepo.save(User.builder()
                .username(username)
                .password(encoder.encode(demoPassword))
                .role(role)
                .fullName(fullName)
                .email(username + "@example.com")
                .build());
    }
}
