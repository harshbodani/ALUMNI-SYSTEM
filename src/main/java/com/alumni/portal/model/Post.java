package com.alumni.portal.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "posts")
public class Post {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "author_id")
    private User author;
    @Enumerated(EnumType.STRING) private Category category;
    private String body;
    private boolean hasImage;
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Post() {}

    public Post(User author, Category category, String body, boolean hasImage) {
        this.author = author;
        this.category = category;
        this.body = body;
        this.hasImage = hasImage;
    }

    public Long getId() { return id; }
    public User getAuthor() { return author; }
    public Category getCategory() { return category; }
    public String getBody() { return body; }
    public boolean isHasImage() { return hasImage; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
