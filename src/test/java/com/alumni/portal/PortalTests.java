package com.alumni.portal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.alumni.portal.model.*;
import com.alumni.portal.repo.*;
import com.alumni.portal.service.Mailer;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PortalTests {
    private static final String PASSWORD = "a-long-test-password";

    @Autowired MockMvc mvc;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @MockitoBean Mailer mailer;
    @Autowired UserRepository users;
    @Autowired PostRepository posts;
    @Autowired JobRepository jobs;
    @Autowired EventRepository events;
    @Autowired MentorshipRepository mentorships;
    @Autowired PasswordEncoder encoder;

    private User create(Role role, Status status) {
        String email = UUID.randomUUID() + "@example.com";
        User created = new User("Test " + role, email, encoder.encode(PASSWORD), role, status);
        created.setEmailVerified(true);
        return users.save(created);
    }

    private static RequestPostProcessor as(User u) {
        return user(u.getEmail()).roles(u.getRole().name());
    }

    private void register(String email, String role) throws Exception {
        mvc.perform(post("/register").with(csrf()).param("name", "New Person").param("email", email)
            .param("password", PASSWORD).param("role", role).param("skills", "java"));
    }

    /** The token from the newest link of this kind sent to this address. */
    private String emailedToken(String email, String marker) {
        var body = ArgumentCaptor.forClass(String.class);
        verify(mailer, atLeastOnce()).send(eq(email), anyString(), body.capture());
        String text = body.getAllValues().stream().filter(b -> b.contains(marker))
            .reduce((first, second) -> second).orElseThrow();
        assertThat(text).contains("https://portal.example" + marker);
        return text.substring(text.indexOf(marker) + marker.length()).split("\\s")[0];
    }

    @Test
    void passwordResetWorksOnceAndEndsOldSessions() throws Exception {
        User student = create(Role.STUDENT, Status.APPROVED);
        var session = (MockHttpSession) mvc.perform(formLogin().user("email", student.getEmail()).password(PASSWORD))
            .andReturn().getRequest().getSession(false);
        mvc.perform(get("/feed").session(session)).andExpect(status().isOk());

        mvc.perform(post("/forgot").with(csrf()).param("email", student.getEmail()));
        String token = emailedToken(student.getEmail(), "/reset?token=");
        mvc.perform(get("/reset").param("token", token)).andExpect(status().isOk());
        mvc.perform(post("/reset").with(csrf()).param("token", token).param("password", "short"))
            .andExpect(status().isOk());
        mvc.perform(post("/reset").with(csrf()).param("token", token).param("password", "a-brand-new-password"))
            .andExpect(redirectedUrl("/login"));
        mvc.perform(post("/reset").with(csrf()).param("token", token).param("password", "another-password-1"))
            .andExpect(redirectedUrl("/forgot"));

        mvc.perform(get("/feed").session(session)).andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin().user("email", student.getEmail()).password(PASSWORD)).andExpect(unauthenticated());
        mvc.perform(formLogin().user("email", student.getEmail()).password("a-brand-new-password"))
            .andExpect(authenticated());
    }

    @Test
    void expiredLinksFailAndEmailsAreLimited() throws Exception {
        User student = create(Role.STUDENT, Status.APPROVED);
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/forgot").with(csrf()).param("email", student.getEmail()));
        }
        verify(mailer, times(3)).send(eq(student.getEmail()), anyString(), anyString());
        String token = emailedToken(student.getEmail(), "/reset?token=");
        jdbc.update("update account_tokens set expires_at = timestamp '2000-01-01 00:00:00' where user_id = ?",
            student.getId());
        mvc.perform(post("/reset").with(csrf()).param("token", token).param("password", "a-brand-new-password"))
            .andExpect(redirectedUrl("/forgot"));
    }

    @Test
    void deletingAnAccountNeedsThePasswordAndRemovesItsData() throws Exception {
        User alumni = create(Role.ALUMNI, Status.APPROVED);
        User student = create(Role.STUDENT, Status.APPROVED);
        Post post = posts.save(new Post(alumni, Category.UPDATE, "hello", false));
        mentorships.save(new MentorshipRequest(student, alumni, "hi"));
        Job job = jobs.save(new Job(alumni, "t", "c", "l", "d", "https://example.com"));
        Event own = events.save(new Event(alumni, "t", LocalDateTime.of(2099, 1, 1, 10, 0), "l", "d"));
        own.getAttendeeIds().add(student.getId());
        events.save(own);
        Event other = events.save(new Event(student, "t", LocalDateTime.of(2099, 1, 1, 10, 0), "l", "d"));
        other.getAttendeeIds().add(alumni.getId());
        events.save(other);

        mvc.perform(post("/account/delete").with(csrf()).with(as(alumni))
            .param("password", "wrong-password").param("confirm", "true"));
        assertThat(users.existsById(alumni.getId())).isTrue();

        mvc.perform(post("/account/delete").with(csrf()).with(as(alumni))
            .param("password", PASSWORD).param("confirm", "true")).andExpect(redirectedUrl("/login"));
        assertThat(users.existsById(alumni.getId())).isFalse();
        assertThat(posts.existsById(post.getId())).isFalse();
        assertThat(jobs.existsById(job.getId())).isFalse();
        assertThat(events.existsById(own.getId())).isFalse();
        assertThat(events.findById(other.getId()).orElseThrow().getAttendeeIds()).doesNotContain(alumni.getId());
        assertThat(mentorships.findByStudentIdOrderByCreatedAtDesc(student.getId())).isEmpty();
    }

    @Test
    void registrationNeedsApprovalAndPasswordIsHashed() throws Exception {
        register("new@example.com", "STUDENT");
        User created = users.findByEmail("new@example.com").orElseThrow();
        assertThat(created.getStatus()).isEqualTo(Status.PENDING);
        assertThat(created.getPasswordHash()).isNotEqualTo(PASSWORD).startsWith("$2");
        mvc.perform(formLogin().user("email", "new@example.com").password(PASSWORD)).andExpect(unauthenticated());

        mvc.perform(post("/admin/users/" + created.getId()).with(csrf())
            .with(user("admin@example.com").roles("ADMIN")).param("approve", "true"))
            .andExpect(redirectedUrl("/admin"));
        // approved, but the address is not confirmed yet
        mvc.perform(formLogin().user("email", "new@example.com").password(PASSWORD)).andExpect(unauthenticated());
        mvc.perform(post("/verify").with(csrf()).param("token", emailedToken("new@example.com", "/verify?token=")))
            .andExpect(redirectedUrl("/login"));
        mvc.perform(formLogin().user("email", "new@example.com").password(PASSWORD)).andExpect(authenticated());
    }

    @Test
    void nobodyCanRegisterAsAdmin() throws Exception {
        register("sneaky@example.com", "ADMIN");
        assertThat(users.findByEmail("sneaky@example.com")).isEmpty();
    }

    @Test
    void protectedPagesAndAdminActionsAreClosed() throws Exception {
        mvc.perform(get("/directory")).andExpect(status().is3xxRedirection());
        User student = create(Role.STUDENT, Status.APPROVED);
        User waiting = create(Role.STUDENT, Status.PENDING);
        mvc.perform(get("/admin").with(as(student))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/users/" + waiting.getId()).with(csrf()).with(as(student)).param("approve", "true"))
            .andExpect(status().isForbidden());
        // a form without the CSRF token is refused
        mvc.perform(post("/jobs").with(as(student))).andExpect(status().isForbidden());
    }

    @Test
    void suspendedAccountLosesAccess() throws Exception {
        User student = create(Role.STUDENT, Status.REJECTED);
        mvc.perform(get("/feed").with(as(student))).andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void repeatedWrongPasswordsAreBlocked() throws Exception {
        User student = create(Role.STUDENT, Status.APPROVED);
        for (int i = 0; i < 5; i++) {
            mvc.perform(formLogin().user("email", student.getEmail()).password("wrong-password"));
        }
        mvc.perform(formLogin().user("email", student.getEmail()).password(PASSWORD))
            .andExpect(redirectedUrl("/login?locked"));
    }

    @Test
    void feedAcceptsRealImagesOnlyAndOnlyOwnersDelete() throws Exception {
        User author = create(Role.ALUMNI, Status.APPROVED);
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0};
        long before = posts.count();

        mvc.perform(multipart("/feed").file(new MockMultipartFile("image", "x.png", "image/png", "<script>".getBytes()))
            .param("body", "fake").param("category", "AWARD").with(csrf()).with(as(author)));
        assertThat(posts.count()).isEqualTo(before);

        mvc.perform(multipart("/feed").file(new MockMultipartFile("image", "x.png", "image/png", png))
            .param("body", "<b>real</b>").param("category", "AWARD").with(csrf()).with(as(author)));
        Post saved = posts.findAll().stream().filter(p -> p.getAuthor().getId().equals(author.getId()))
            .findFirst().orElseThrow();
        mvc.perform(get("/feed/" + saved.getId() + "/image").with(as(author)))
            .andExpect(content().contentType("image/png")).andExpect(content().bytes(png));
        mvc.perform(get("/feed").with(as(author)))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("&lt;b&gt;real")));

        User other = create(Role.STUDENT, Status.APPROVED);
        mvc.perform(post("/feed/" + saved.getId() + "/delete").with(csrf()).with(as(other)))
            .andExpect(status().isForbidden());
        mvc.perform(post("/feed/" + saved.getId() + "/delete").with(csrf()).with(as(author)))
            .andExpect(redirectedUrl("/feed"));
    }

    @Test
    void mentorshipJobsAndEventsWorkAndEveryPageRenders() throws Exception {
        User student = create(Role.STUDENT, Status.APPROVED);
        User alumni = create(Role.ALUMNI, Status.APPROVED);
        student.setSkills("Java, design");
        users.save(student);

        mvc.perform(post("/profile").with(csrf()).with(as(alumni)).param("name", "Asha")
            .param("skills", "java").param("mentorAvailable", "true"));
        assertThat(users.findById(alumni.getId()).orElseThrow().isMentorAvailable()).isTrue();

        mvc.perform(get("/mentorship").with(as(student)))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("You share: java")));
        mvc.perform(post("/mentorship").with(csrf()).with(as(student))
            .param("mentorId", alumni.getId().toString()).param("message", "Help with interviews"));
        var request = mentorships.findByStudentIdOrderByCreatedAtDesc(student.getId()).get(0);
        mvc.perform(post("/mentorship/" + request.getId() + "/answer").with(csrf()).with(as(student))
            .param("accept", "true")).andExpect(status().isNotFound());
        mvc.perform(post("/mentorship/" + request.getId() + "/answer").with(csrf()).with(as(alumni))
            .param("accept", "true")).andExpect(redirectedUrl("/mentorship"));

        mvc.perform(post("/jobs").with(csrf()).with(as(student))).andExpect(status().isForbidden());
        long before = jobs.count();
        mvc.perform(post("/jobs").with(csrf()).with(as(alumni)).param("title", "Intern").param("company", "Acme")
            .param("location", "Jaipur").param("description", "Work").param("applyUrl", "javascript:alert(1)"));
        assertThat(jobs.count()).isEqualTo(before);
        mvc.perform(post("/jobs").with(csrf()).with(as(alumni)).param("title", "Intern").param("company", "Acme")
            .param("location", "Jaipur").param("description", "Work").param("applyUrl", "https://example.com"));
        assertThat(jobs.count()).isEqualTo(before + 1);

        mvc.perform(post("/events").with(csrf()).with(as(alumni)).param("title", "Meetup")
            .param("startsAt", "2099-01-01T18:00").param("location", "Campus").param("description", "Talk"));
        Long eventId = events.findAll().get(0).getId();
        mvc.perform(post("/events/" + eventId + "/rsvp").with(csrf()).with(as(student)));
        assertThat(events.findById(eventId).orElseThrow().getAttendeeIds()).contains(student.getId());

        User admin = users.findByEmail("admin@example.com").orElseThrow();
        for (User u : new User[] {student, alumni, admin}) {
            for (String path : new String[] {"/", "/feed", "/feed?category=AWARD", "/directory?q=java",
                    "/mentorship", "/jobs", "/events", "/profile"}) {
                mvc.perform(get(path).with(as(u))).andExpect(status().isOk());
            }
        }
        mvc.perform(get("/admin").with(as(admin))).andExpect(status().isOk());
        for (String path : new String[] {"/", "/login", "/register", "/forgot", "/verify/resend",
                "/verify?token=x", "/reset?token=x"}) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
        // real forms must carry the CSRF token, or sign-in would fail in a browser
        for (String path : new String[] {"/login", "/register"}) {
            mvc.perform(get(path)).andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")));
        }
    }
}
