package com.alumni.portal.model;

import jakarta.persistence.*;

@Entity
@Table(name = "post_images")
public class PostImage {
    @Id private Long postId;
    private String contentType;
    @Column(length = 2_097_152) private byte[] data;

    protected PostImage() {}

    public PostImage(Long postId, String contentType, byte[] data) {
        this.postId = postId;
        this.contentType = contentType;
        this.data = data;
    }

    public String getContentType() { return contentType; }
    public byte[] getData() { return data; }
}
