package com.alumni.portal.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "mentorship_requests")
public class MentorshipRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id")
    private User student;
    @ManyToOne(optional = false) @JoinColumn(name = "mentor_id")
    private User mentor;
    private String message;
    @Enumerated(EnumType.STRING) private RequestStatus status = RequestStatus.PENDING;
    private LocalDateTime createdAt = LocalDateTime.now();

    protected MentorshipRequest() {}

    public MentorshipRequest(User student, User mentor, String message) {
        this.student = student;
        this.mentor = mentor;
        this.message = message;
    }

    public Long getId() { return id; }
    public User getStudent() { return student; }
    public User getMentor() { return mentor; }
    public String getMessage() { return message; }
    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }
}
