package com.alumni.portal.security;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Blocks an email and IP pair for 15 minutes after 5 wrong passwords. Held in memory (one server). */
@Component
public class LoginAttempts {
    private static final int LIMIT = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private record Failures(int count, Instant since) {
        boolean expired() { return since.plus(WINDOW).isBefore(Instant.now()); }
    }

    private final Map<String, Failures> failures = new ConcurrentHashMap<>();

    static String key(HttpServletRequest request) {
        String email = request.getParameter("email");
        return request.getRemoteAddr() + "|" + (email == null ? "" : email.trim().toLowerCase(Locale.ROOT));
    }

    boolean blocked(String key) {
        Failures f = failures.get(key);
        return f != null && !f.expired() && f.count() >= LIMIT;
    }

    void failed(String key) {
        if (failures.size() > 10_000) failures.values().removeIf(Failures::expired);
        failures.merge(key, new Failures(1, Instant.now()),
            (old, first) -> old.expired() ? first : new Failures(old.count() + 1, old.since()));
    }

    void succeeded(String key) {
        failures.remove(key);
    }
}
