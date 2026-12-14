package com.alumni.portal.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "post_images")
public class PostImage {
    @Id private Long postId;
    private String contentType;
    @JdbcTypeCode(SqlTypes.VARBINARY) private byte[] data;

    protected PostImage() {}

    public PostImage(Long postId, String contentType, byte[] data) {
        this.postId = postId;
        this.contentType = contentType;
        this.data = data;
    }

    public String getContentType() { return contentType; }
    public byte[] getData() { return data; }
}
