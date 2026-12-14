package com.alumni.portal.repo;

import com.alumni.portal.model.*;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MentorshipRepository extends JpaRepository<MentorshipRequest, Long> {
    List<MentorshipRequest> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    List<MentorshipRequest> findByMentorIdOrderByCreatedAtDesc(Long mentorId);
    boolean existsByStudentIdAndMentorIdAndStatusIn(Long studentId, Long mentorId, Collection<RequestStatus> statuses);
}
