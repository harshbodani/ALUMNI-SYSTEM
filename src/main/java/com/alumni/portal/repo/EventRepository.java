package com.alumni.portal.repo;

import com.alumni.portal.model.Event;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByStartsAtAfterOrderByStartsAt(LocalDateTime after);
}
