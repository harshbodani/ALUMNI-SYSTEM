package com.alumni.portal.repo;

import com.alumni.portal.model.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByStatusOrderByCreatedAt(Status status);
    List<User> findByRoleAndStatusAndMentorAvailableTrue(Role role, Status status);

    @Query("""
        select u from User u
        where u.status = com.alumni.portal.model.Status.APPROVED
          and u.role = com.alumni.portal.model.Role.ALUMNI
          and (lower(u.name) like :q escape '!'
            or lower(coalesce(u.skills, '')) like :q escape '!'
            or lower(coalesce(u.company, '')) like :q escape '!'
            or lower(coalesce(u.location, '')) like :q escape '!')
        order by u.name""")
    Page<User> searchAlumni(@Param("q") String likePattern, Pageable page);
}
