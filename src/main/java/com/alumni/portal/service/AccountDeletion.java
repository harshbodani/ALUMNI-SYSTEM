package com.alumni.portal.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Removes a user and everything they created, in one transaction. */
@Service
public class AccountDeletion {
    private final JdbcTemplate jdbc;

    public AccountDeletion(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void delete(Long userId) {
        // post images, event attendee lists and tokens follow through "on delete cascade"
        jdbc.update("delete from posts where author_id = ?", userId);
        jdbc.update("delete from mentorship_requests where student_id = ? or mentor_id = ?", userId, userId);
        jdbc.update("delete from jobs where posted_by = ?", userId);
        jdbc.update("delete from event_attendees where user_id = ?", userId);
        jdbc.update("delete from events where created_by = ?", userId);
        jdbc.update("delete from users where id = ?", userId);
    }
}
