package com.swajyot.log.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.swajyot.log.model.Event;
import com.swajyot.log.model.EventCategory;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    
    // Find events by date range
    @Query("SELECT e FROM Event e WHERE e.start >= :startDate AND e.end <= :endDate ORDER BY e.start")
    List<Event> findEventsByDateRange(@Param("startDate") LocalDateTime startDate, 
                                     @Param("endDate") LocalDateTime endDate);
    
    // Find events by category
    List<Event> findByCategoryOrderByStartAsc(EventCategory category);
    
    // Find events by created user
    List<Event> findByCreatedByOrderByStartAsc(Long createdBy);
    
    // Find events by title or description containing text
    @Query("SELECT e FROM Event e WHERE LOWER(e.title) LIKE LOWER(CONCAT('%', :searchText, '%')) " +
           "OR LOWER(e.description) LIKE LOWER(CONCAT('%', :searchText, '%')) " +
           "OR LOWER(e.location) LIKE LOWER(CONCAT('%', :searchText, '%')) ORDER BY e.start")
    List<Event> searchEvents(@Param("searchText") String searchText);
    
    // Find upcoming events (next 7 days)
    @Query("SELECT e FROM Event e WHERE e.start >= :now AND e.start <= :nextWeek ORDER BY e.start")
    List<Event> findUpcomingEvents(@Param("now") LocalDateTime now, 
                                  @Param("nextWeek") LocalDateTime nextWeek);
    
    // Find today's events
    @Query("SELECT e FROM Event e WHERE DATE(e.start) = DATE(:today) ORDER BY e.start")
    List<Event> findTodayEvents(@Param("today") LocalDateTime today);
    
    // Count events by category
    Long countByCategory(EventCategory category);
    
    // Find events with reminders that need to be sent
    @Query("SELECT DISTINCT e FROM Event e JOIN e.reminders r WHERE r.isSent = false " +
           "AND e.start <= :reminderTime ORDER BY e.start")
    List<Event> findEventsWithPendingReminders(@Param("reminderTime") LocalDateTime reminderTime);
}
