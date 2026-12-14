package com.alumni.portal.repo;

import com.alumni.portal.model.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostRepository extends JpaRepository<Post, Long> {
    Page<Post> findAllByOrderByCreatedAtDesc(Pageable page);
    Page<Post> findByCategoryOrderByCreatedAtDesc(Category category, Pageable page);
}
