package com.alumni.portal.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Hourly limits held in memory (one server). */
@Component
public class RateLimiter {
    private static final Duration WINDOW = Duration.ofHours(1);

    private record Uses(int count, Instant since) {
        boolean expired() { return since.plus(WINDOW).isBefore(Instant.now()); }
    }

    private final Map<String, Uses> uses = new ConcurrentHashMap<>();
    private final int perIp;

    public RateLimiter(@Value("${app.limit.per-ip-per-hour}") int perIp) {
        this.perIp = perIp;
    }

    public boolean allowIp(String ip) {
        return allow("ip:" + ip, perIp);
    }

    public boolean allow(String key, int limit) {
        if (uses.size() > 10_000) uses.values().removeIf(Uses::expired);
        return uses.merge(key, new Uses(1, Instant.now()),
            (old, first) -> old.expired() ? first : new Uses(old.count() + 1, old.since())).count() <= limit;
    }
}
