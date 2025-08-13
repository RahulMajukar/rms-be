package com.swajyot.log.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.swajyot.log.dto.CreateEventRequest;
import com.swajyot.log.dto.EventDTO;
import com.swajyot.log.dto.EventStatsDTO;
import com.swajyot.log.model.EventCategory;
import com.swajyot.log.service.EventService;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
@Slf4j
//@CrossOrigin(origins = "*", maxAge = 3600)
@CrossOrigin(origins = "http://localhost:5173")
public class EventController {
    
    private final EventService eventService;
    
    // Helper method to extract user email from header
    private String getUserEmail(String userEmailHeader) {
        if (userEmailHeader == null || userEmailHeader.trim().isEmpty()) {
            throw new RuntimeException("User email is required");
        }
        return userEmailHeader.trim();
    }
    
    // Helper method to extract user ID from header
    private Long getUserId(String userIdHeader) {
        if (userIdHeader == null || userIdHeader.trim().isEmpty()) {
            return 1L; // Default fallback
        }
        try {
            return Long.parseLong(userIdHeader);
        } catch (NumberFormatException e) {
            return 1L; // Default fallback
        }
    }
    
    @GetMapping
    public ResponseEntity<List<EventDTO>> getAllEvents() {
        try {
            List<EventDTO> events = eventService.getAllEvents();
            return ResponseEntity.ok(events);
        } catch (Exception e) {
            log.error("Error fetching all events", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    // NEW: Get user-specific events (owned + attending)
    @GetMapping("/user")
    public ResponseEntity<List<EventDTO>> getUserEvents(
            @RequestHeader(value = "User-Email", required = true) String userEmailHeader) {
        try {
            String userEmail = getUserEmail(userEmailHeader);
            List<EventDTO> events = eventService.getUserEvents(userEmail);
            return ResponseEntity.ok(events);
        } catch (RuntimeException e) {
            log.error("Error fetching user events: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error fetching user events", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    // NEW: Get events created by user
    @GetMapping("/user/created")
    public ResponseEntity<List<EventDTO>> getEventsCreatedByUser(
            @RequestHeader(value = "User-ID", required = false) String userIdHeader) {
        try {
            Long userId = getUserId(userIdHeader);
            List<EventDTO> events = eventService.getEventsCreatedByUser(userId);
            return ResponseEntity.ok(events);
        } catch (Exception e) {
            log.error("Error fetching events created by user", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    // NEW: Get events user is attending
    @GetMapping("/user/attending")
    public ResponseEntity<List<EventDTO>> getEventsUserAttending(
            @RequestHeader(value = "User-Email", required = true) String userEmailHeader) {
        try {
            String userEmail = getUserEmail(userEmailHeader);
            List<EventDTO> events = eventService.getEventsUserAttending(userEmail);
            return ResponseEntity.ok(events);
        } catch (RuntimeException e) {
            log.error("Error fetching events user is attending: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error fetching events user is attending", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<EventDTO> getEventById(@PathVariable Long id) {
        try {
            EventDTO event = eventService.getEventById(id);
            return ResponseEntity.ok(event);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Error fetching event with id: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    // NEW: Get event by ID with user context
    @GetMapping("/{id}/user")
    public ResponseEntity<EventDTO> getEventByIdWithUserContext(
            @PathVariable Long id,
            @RequestHeader(value = "User-Email", required = true) String userEmailHeader) {
        try {
            String userEmail = getUserEmail(userEmailHeader);
            EventDTO event = eventService.getEventByIdWithUserContext(id, userEmail);
            return ResponseEntity.ok(event);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Error fetching event with id: {} for user", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @GetMapping("/range")
    public ResponseEntity<List<EventDTO>> getEventsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        try {
            List<EventDTO> events = eventService.getEventsByDateRange(startDate, endDate);
            return ResponseEntity.ok(events);
        } catch (Exception e) {
            log.error("Error fetching events by date range", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    // NEW: Get events by date range for specific user
    @GetMapping("/user/range")
    public ResponseEntity<List<EventDTO>> getUserEventsByDateRange(
            @RequestHeader(value = "User-Email", required = true) String userEmailHeader,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        try {
            String userEmail = getUserEmail(userEmailHeader);
            List<EventDTO> events = eventService.getUserEventsByDateRange(userEmail, startDate, endDate);
            return ResponseEntity.ok(events);
        } catch (RuntimeException e) {
            log.error("Error fetching user events by date range: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error fetching user events by date range", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @GetMapping("/category/{category}")
    public ResponseEntity<List<EventDTO>> getEventsByCategory(@PathVariable EventCategory category) {
        try {
            List<EventDTO> events = eventService.getEventsByCategory(category);
            return ResponseEntity.ok(events);
        } catch (Exception e) {
            log.error("Error fetching events by category: {}", category, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    // NEW: Get events by category for specific user
    @GetMapping("/user/category/{category}")
    public ResponseEntity<List<EventDTO>> getUserEventsByCategory(
            @RequestHeader(value = "User-Email", required = true) String userEmailHeader,
            @PathVariable EventCategory category) {
        try {
            String userEmail = getUserEmail(userEmailHeader);
            List<EventDTO> events = eventService.getUserEventsByCategory(userEmail, category);
            return ResponseEntity.ok(events);
        } catch (RuntimeException e) {
            log.error("Error fetching user events by category: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error fetching user events by category: {}", category, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @GetMapping("/search")
    public ResponseEntity<List<EventDTO>> searchEvents(@RequestParam String q) {
        try {
            List<EventDTO> events = eventService.searchEvents(q);
            return ResponseEntity.ok(events);
        } catch (Exception e) {
            log.error("Error searching events with query: {}", q, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    // NEW: Search events for specific user
    @GetMapping("/user/search")
    public ResponseEntity<List<EventDTO>> searchUserEvents(
            @RequestHeader(value = "User-Email", required = true) String userEmailHeader,
            @RequestParam String q) {
        try {
            String userEmail = getUserEmail(userEmailHeader);
            List<EventDTO> events = eventService.searchUserEvents(userEmail, q);
            return ResponseEntity.ok(events);
        } catch (RuntimeException e) {
            log.error("Error searching user events: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error searching user events with query: {}", q, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @GetMapping("/upcoming")
    public ResponseEntity<List<EventDTO>> getUpcomingEvents() {
        try {
            List<EventDTO> events = eventService.getUpcomingEvents();
            return ResponseEntity.ok(events);
        } catch (Exception e) {
            log.error("Error fetching upcoming events", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    // NEW: Get upcoming events for specific user
    @GetMapping("/user/upcoming")
    public ResponseEntity<List<EventDTO>> getUserUpcomingEvents(
            @RequestHeader(value = "User-Email", required = true) String userEmailHeader) {
        try {
            String userEmail = getUserEmail(userEmailHeader);
            List<EventDTO> events = eventService.getUserUpcomingEvents(userEmail);
            return ResponseEntity.ok(events);
        } catch (RuntimeException e) {
            log.error("Error fetching user upcoming events: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error fetching user upcoming events", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @GetMapping("/today")
    public ResponseEntity<List<EventDTO>> getTodayEvents() {
        try {
            List<EventDTO> events = eventService.getTodayEvents();
            return ResponseEntity.ok(events);
        } catch (Exception e) {
            log.error("Error fetching today's events", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    // NEW: Get today's events for specific user
    @GetMapping("/user/today")
    public ResponseEntity<List<EventDTO>> getUserTodayEvents(
            @RequestHeader(value = "User-Email", required = true) String userEmailHeader) {
        try {
            String userEmail = getUserEmail(userEmailHeader);
            List<EventDTO> events = eventService.getUserTodayEvents(userEmail);
            return ResponseEntity.ok(events);
        } catch (RuntimeException e) {
            log.error("Error fetching user today events: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error fetching user today events", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @GetMapping("/stats")
    public ResponseEntity<EventStatsDTO> getEventStats() {
        try {
            EventStatsDTO stats = eventService.getEventStats();
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            log.error("Error fetching event statistics", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    // NEW: Get user-specific event statistics
    @GetMapping("/user/stats")
    public ResponseEntity<EventStatsDTO> getUserEventStats(
            @RequestHeader(value = "User-Email", required = true) String userEmailHeader) {
        try {
            String userEmail = getUserEmail(userEmailHeader);
            EventStatsDTO stats = eventService.getUserEventStats(userEmail);
            return ResponseEntity.ok(stats);
        } catch (RuntimeException e) {
            log.error("Error fetching user event statistics: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error fetching user event statistics", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @PostMapping
    public ResponseEntity<EventDTO> createEvent(
            @Valid @RequestBody CreateEventRequest request,
            @RequestHeader(value = "User-ID", required = false) String userIdHeader,
            @RequestHeader(value = "User-Email", required = true) String userEmailHeader) {
        try {
            Long userId = getUserId(userIdHeader);
            String userEmail = getUserEmail(userEmailHeader);
            
            EventDTO event = eventService.createEvent(request, userId, userEmail);
            return ResponseEntity.status(HttpStatus.CREATED).body(event);
        } catch (RuntimeException e) {
            log.error("Error creating event: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error creating event", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<EventDTO> updateEvent(
            @PathVariable Long id,
            @Valid @RequestBody CreateEventRequest request,
            @RequestHeader(value = "User-ID", required = false) String userIdHeader,
            @RequestHeader(value = "User-Email", required = true) String userEmailHeader) {
        try {
            Long userId = getUserId(userIdHeader);
            String userEmail = getUserEmail(userEmailHeader);
            
            EventDTO event = eventService.updateEvent(id, request, userId, userEmail);
            return ResponseEntity.ok(event);
        } catch (RuntimeException e) {
            log.error("Error updating event: {}", e.getMessage());
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.notFound().build();
            } else if (e.getMessage().contains("permission")) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            } else {
                return ResponseEntity.badRequest().build();
            }
        } catch (Exception e) {
            log.error("Error updating event with id: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEvent(
            @PathVariable Long id,
            @RequestHeader(value = "User-ID", required = false) String userIdHeader,
            @RequestHeader(value = "User-Email", required = true) String userEmailHeader) {
        try {
            Long userId = getUserId(userIdHeader);
            String userEmail = getUserEmail(userEmailHeader);
            
            eventService.deleteEvent(id, userId, userEmail);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            log.error("Error deleting event: {}", e.getMessage());
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.notFound().build();
            } else if (e.getMessage().contains("permission")) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            } else {
                return ResponseEntity.badRequest().build();
            }
        } catch (Exception e) {
            log.error("Error deleting event with id: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}