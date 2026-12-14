package com.alumni.portal.service;

import com.alumni.portal.model.*;
import com.alumni.portal.repo.UserRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first admin from ADMIN_EMAIL and ADMIN_PASSWORD. There is no default password. */
@Component
public class AdminBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;

    public AdminBootstrap(UserRepository users, PasswordEncoder encoder,
                          @Value("${app.admin-email}") String email,
                          @Value("${app.admin-password}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isEmpty()) return;
        var existing = users.findByEmail(email);
        if (existing.isPresent()) {
            if (existing.get().getRole() != Role.ADMIN) {
                log.warn("ADMIN_EMAIL belongs to a non-admin account, so no admin was created");
            }
            return;
        }
        if (password.length() < 12) {
            log.warn("ADMIN_PASSWORD must be at least 12 characters, so no admin was created");
            return;
        }
        User admin = new User("Administrator", email, encoder.encode(password), Role.ADMIN, Status.APPROVED);
        admin.setEmailVerified(true);
        users.save(admin);
        log.info("Admin account created");
    }
}
