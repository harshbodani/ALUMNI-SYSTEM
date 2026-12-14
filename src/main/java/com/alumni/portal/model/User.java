package com.alumni.portal.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String email;
    private String passwordHash;
    @Enumerated(EnumType.STRING) private Role role;
    @Enumerated(EnumType.STRING) private Status status;
    private String headline;
    private String company;
    private String location;
    private String skills;
    private String linkedin;
    private String bio;
    private boolean mentorAvailable;
    private boolean emailVerified;
    private int sessionVersion;
    private LocalDateTime createdAt = LocalDateTime.now();

    protected User() {}

    public User(String name, String email, String passwordHash, Role role, Status status) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.status = status;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }
    public int getSessionVersion() { return sessionVersion; }

    /** Also signs out every existing session. */
    public void changePassword(String newHash) {
        this.passwordHash = newHash;
        this.sessionVersion++;
    }
    public Role getRole() { return role; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }
    public String getLinkedin() { return linkedin; }
    public void setLinkedin(String linkedin) { this.linkedin = linkedin; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public boolean isMentorAvailable() { return mentorAvailable; }
    public void setMentorAvailable(boolean mentorAvailable) { this.mentorAvailable = mentorAvailable; }
}
