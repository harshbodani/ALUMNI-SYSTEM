package com.alumni.portal.service;

import com.alumni.portal.model.User;
import com.alumni.portal.repo.UserRepository;
import java.security.Principal;
import org.springframework.stereotype.Service;

@Service
public class CurrentUser {
    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    public User of(Principal principal) {
        return users.findByEmail(principal.getName()).orElseThrow();
    }
}
