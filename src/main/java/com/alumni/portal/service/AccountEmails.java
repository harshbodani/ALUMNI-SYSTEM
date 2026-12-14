package com.alumni.portal.service;

import com.alumni.portal.model.TokenPurpose;
import com.alumni.portal.model.User;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AccountEmails {
    private static final int PER_ADDRESS_PER_HOUR = 3;

    private final Tokens tokens;
    private final Mailer mailer;
    private final RateLimiter limiter;
    private final String url;

    public AccountEmails(Tokens tokens, Mailer mailer, RateLimiter limiter, @Value("${app.url}") String url) {
        this.tokens = tokens;
        this.mailer = mailer;
        this.limiter = limiter;
        this.url = url.replaceAll("/+$", "");
    }

    private boolean allowed(User user) {
        return limiter.allow("mail:" + user.getEmail(), PER_ADDRESS_PER_HOUR);
    }

    public void verification(User user) {
        if (!allowed(user)) return;
        String token = tokens.issue(user.getId(), TokenPurpose.VERIFY_EMAIL, Duration.ofHours(24));
        mailer.send(user.getEmail(), "Confirm your Alumni Portal email",
            "Open this link within 24 hours to confirm your email:\n\n" + url + "/verify?token=" + token
                + "\n\nIf you did not register, ignore this message.");
    }

    public void passwordReset(User user) {
        if (!allowed(user)) return;
        String token = tokens.issue(user.getId(), TokenPurpose.RESET_PASSWORD, Duration.ofMinutes(30));
        mailer.send(user.getEmail(), "Reset your Alumni Portal password",
            "Open this link within 30 minutes to choose a new password:\n\n" + url + "/reset?token=" + token
                + "\n\nIf you did not ask for this, ignore this message.");
    }

    public void alreadyRegistered(User user) {
        if (!user.isEmailVerified()) {
            verification(user);
        } else if (allowed(user)) {
            mailer.send(user.getEmail(), "You already have an Alumni Portal account",
                "Someone tried to register with this email. To get back in, visit " + url + "/forgot");
        }
    }
}
