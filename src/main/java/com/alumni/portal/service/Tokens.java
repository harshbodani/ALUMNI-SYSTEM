package com.alumni.portal.service;

import com.alumni.portal.model.TokenPurpose;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Single-use emailed links. Only a hash is stored, so a database leak does not expose live links. */
@Service
public class Tokens {
    private final JdbcTemplate jdbc;
    private final SecureRandom random = new SecureRandom();

    public Tokens(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Replaces any earlier link of the same kind for this user. */
    @Transactional
    public String issue(Long userId, TokenPurpose purpose, Duration lifetime) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        jdbc.update("delete from account_tokens where user_id = ? and purpose = ?", userId, purpose.name());
        jdbc.update("insert into account_tokens (token_hash, user_id, purpose, expires_at) values (?, ?, ?, ?)",
            hash(token), userId, purpose.name(), Timestamp.from(Instant.now().plus(lifetime)));
        return token;
    }

    /** Returns the owner if the link is valid, and uses it up. */
    @Transactional
    public Optional<Long> consume(String token, TokenPurpose purpose) {
        String hash = hash(token);
        var owner = jdbc.queryForList(
            "select user_id from account_tokens where token_hash = ? and purpose = ? and expires_at > ?",
            Long.class, hash, purpose.name(), Timestamp.from(Instant.now()));
        if (owner.isEmpty()) return Optional.empty();
        // only the request that actually deletes the row may act on it
        int deleted = jdbc.update("delete from account_tokens where token_hash = ?", hash);
        return deleted == 1 ? Optional.of(owner.get(0)) : Optional.empty();
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
