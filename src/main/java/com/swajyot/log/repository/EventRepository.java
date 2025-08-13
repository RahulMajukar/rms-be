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
    
    // Existing queries...
    @Query("SELECT e FROM Event e WHERE e.start >= :startDate AND e.end <= :endDate ORDER BY e.start")
    List<Event> findEventsByDateRange(@Param("startDate") LocalDateTime startDate, 
                                     @Param("endDate") LocalDateTime endDate);
    
    List<Event> findByCategoryOrderByStartAsc(EventCategory category);
    List<Event> findByCreatedByOrderByStartAsc(Long createdBy);
    
    @Query("SELECT e FROM Event e WHERE LOWER(e.title) LIKE LOWER(CONCAT('%', :searchText, '%')) " +
           "OR LOWER(e.description) LIKE LOWER(CONCAT('%', :searchText, '%')) " +
           "OR LOWER(e.location) LIKE LOWER(CONCAT('%', :searchText, '%')) ORDER BY e.start")
    List<Event> searchEvents(@Param("searchText") String searchText);
    
    @Query("SELECT e FROM Event e WHERE e.start >= :now AND e.start <= :nextWeek ORDER BY e.start")
    List<Event> findUpcomingEvents(@Param("now") LocalDateTime now, 
                                  @Param("nextWeek") LocalDateTime nextWeek);
    
    @Query("SELECT e FROM Event e WHERE DATE(e.start) = DATE(:today) ORDER BY e.start")
    List<Event> findTodayEvents(@Param("today") LocalDateTime today);
    
    Long countByCategory(EventCategory category);
    
    @Query("SELECT DISTINCT e FROM Event e JOIN e.reminders r WHERE r.isSent = false " +
           "AND e.start <= :reminderTime ORDER BY e.start")
    List<Event> findEventsWithPendingReminders(@Param("reminderTime") LocalDateTime reminderTime);
    
    // NEW: User-specific queries
    @Query("SELECT DISTINCT e FROM Event e LEFT JOIN e.attendees a " +
           "WHERE e.createdBy = (SELECT u.id FROM User u WHERE u.email = :userEmail) " +
           "OR a.email = :userEmail ORDER BY e.start")
    List<Event> findUserRelatedEvents(@Param("userEmail") String userEmail);
    
    @Query("SELECT DISTINCT e FROM Event e JOIN e.attendees a " +
           "WHERE a.email = :userEmail ORDER BY e.start")
    List<Event> findEventsUserAttending(@Param("userEmail") String userEmail);
    
    @Query("SELECT DISTINCT e FROM Event e LEFT JOIN e.attendees a " +
           "WHERE (e.createdBy = (SELECT u.id FROM User u WHERE u.email = :userEmail) OR a.email = :userEmail) " +
           "AND e.start >= :startDate AND e.end <= :endDate ORDER BY e.start")
    List<Event> findUserEventsByDateRange(@Param("userEmail") String userEmail,
                                         @Param("startDate") LocalDateTime startDate, 
                                         @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT DISTINCT e FROM Event e LEFT JOIN e.attendees a " +
           "WHERE (e.createdBy = (SELECT u.id FROM User u WHERE u.email = :userEmail) OR a.email = :userEmail) " +
           "AND e.category = :category ORDER BY e.start")
    List<Event> findUserEventsByCategory(@Param("userEmail") String userEmail,
                                        @Param("category") EventCategory category);
    
    @Query("SELECT DISTINCT e FROM Event e LEFT JOIN e.attendees a " +
           "WHERE (e.createdBy = (SELECT u.id FROM User u WHERE u.email = :userEmail) OR a.email = :userEmail) " +
           "AND (LOWER(e.title) LIKE LOWER(CONCAT('%', :searchText, '%')) " +
           "OR LOWER(e.description) LIKE LOWER(CONCAT('%', :searchText, '%')) " +
           "OR LOWER(e.location) LIKE LOWER(CONCAT('%', :searchText, '%'))) ORDER BY e.start")
    List<Event> searchUserEvents(@Param("userEmail") String userEmail,
                                @Param("searchText") String searchText);
    
    @Query("SELECT DISTINCT e FROM Event e LEFT JOIN e.attendees a " +
           "WHERE (e.createdBy = (SELECT u.id FROM User u WHERE u.email = :userEmail) OR a.email = :userEmail) " +
           "AND e.start >= :now AND e.start <= :nextWeek ORDER BY e.start")
    List<Event> findUserUpcomingEvents(@Param("userEmail") String userEmail,
                                      @Param("now") LocalDateTime now, 
                                      @Param("nextWeek") LocalDateTime nextWeek);
    
    @Query("SELECT DISTINCT e FROM Event e LEFT JOIN e.attendees a " +
           "WHERE (e.createdBy = (SELECT u.id FROM User u WHERE u.email = :userEmail) OR a.email = :userEmail) " +
           "AND DATE(e.start) = DATE(:today) ORDER BY e.start")
    List<Event> findUserTodayEvents(@Param("userEmail") String userEmail,
                                   @Param("today") LocalDateTime today);
}
