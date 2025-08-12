package com.swajyot.log.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.swajyot.log.model.EventReminder;

import java.util.List;

@Repository
public interface EventReminderRepository extends JpaRepository<EventReminder, Long> {
    List<EventReminder> findByEventId(Long eventId);
    void deleteByEventId(Long eventId);
}
