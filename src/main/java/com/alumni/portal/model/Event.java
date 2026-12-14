package com.alumni.portal.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "events")
public class Event {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "created_by")
    private User createdBy;
    private String title;
    private LocalDateTime startsAt;
    private String location;
    private String description;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "event_attendees", joinColumns = @JoinColumn(name = "event_id"))
    @Column(name = "user_id")
    private Set<Long> attendeeIds = new HashSet<>();

    protected Event() {}

    public Event(User createdBy, String title, LocalDateTime startsAt, String location, String description) {
        this.createdBy = createdBy;
        this.title = title;
        this.startsAt = startsAt;
        this.location = location;
        this.description = description;
    }

    public Long getId() { return id; }
    public User getCreatedBy() { return createdBy; }
    public String getTitle() { return title; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public String getLocation() { return location; }
    public String getDescription() { return description; }
    public Set<Long> getAttendeeIds() { return attendeeIds; }
}
