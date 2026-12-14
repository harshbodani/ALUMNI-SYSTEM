package com.alumni.portal.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "jobs")
public class Job {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "posted_by")
    private User postedBy;
    private String title;
    private String company;
    private String location;
    private String description;
    private String applyUrl;
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Job() {}

    public Job(User postedBy, String title, String company, String location, String description, String applyUrl) {
        this.postedBy = postedBy;
        this.title = title;
        this.company = company;
        this.location = location;
        this.description = description;
        this.applyUrl = applyUrl;
    }

    public Long getId() { return id; }
    public User getPostedBy() { return postedBy; }
    public String getTitle() { return title; }
    public String getCompany() { return company; }
    public String getLocation() { return location; }
    public String getDescription() { return description; }
    public String getApplyUrl() { return applyUrl; }
}
