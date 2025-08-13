package com.swajyot.log.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.swajyot.log.model.EventAttendee;

import java.util.List;

@Repository
public interface EventAttendeeRepository extends JpaRepository<EventAttendee, Long> {
    List<EventAttendee> findByEventId(Long eventId);
    void deleteByEventId(Long eventId);
    
    // NEW: Check if user is attendee
    boolean existsByEventIdAndEmail(Long eventId, String email);
}
