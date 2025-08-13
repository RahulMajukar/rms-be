package com.swajyot.log.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.swajyot.log.dto.CreateEventRequest;
import com.swajyot.log.dto.EventAttendeeDTO;
import com.swajyot.log.dto.EventDTO;
import com.swajyot.log.dto.EventReminderDTO;
import com.swajyot.log.dto.EventStatsDTO;
import com.swajyot.log.model.Event;
import com.swajyot.log.model.EventAttendee;
import com.swajyot.log.model.EventCategory;
import com.swajyot.log.model.EventReminder;
import com.swajyot.log.repository.EventAttendeeRepository;
import com.swajyot.log.repository.EventReminderRepository;
import com.swajyot.log.repository.EventRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class EventService {
    
    private final EventRepository eventRepository;
    private final EventAttendeeRepository attendeeRepository;
    private final EventReminderRepository reminderRepository;
    
    public List<EventDTO> getAllEvents() {
        log.info("Fetching all events");
        return eventRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    // NEW: Get events specific to a user (owned + attending)
    public List<EventDTO> getUserEvents(String userEmail) {
        log.info("Fetching events for user: {}", userEmail);
        return eventRepository.findUserRelatedEvents(userEmail).stream()
                .map(event -> convertToDTOWithUserContext(event, userEmail))
                .collect(Collectors.toList());
    }
    
    // NEW: Get events created by user
    public List<EventDTO> getEventsCreatedByUser(Long userId) {
        log.info("Fetching events created by user: {}", userId);
        return eventRepository.findByCreatedByOrderByStartAsc(userId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    // NEW: Get events where user is attendee
    public List<EventDTO> getEventsUserAttending(String userEmail) {
        log.info("Fetching events user is attending: {}", userEmail);
        return eventRepository.findEventsUserAttending(userEmail).stream()
                .map(event -> convertToDTOWithUserContext(event, userEmail))
                .collect(Collectors.toList());
    }
    
    public EventDTO getEventById(Long id) {
        log.info("Fetching event with id: {}", id);
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + id));
        return convertToDTO(event);
    }
    
    // NEW: Get event by ID with user context
    public EventDTO getEventByIdWithUserContext(Long id, String userEmail) {
        log.info("Fetching event with id: {} for user: {}", id, userEmail);
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + id));
        return convertToDTOWithUserContext(event, userEmail);
    }
    
    public List<EventDTO> getEventsByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        log.info("Fetching events between {} and {}", startDate, endDate);
        return eventRepository.findEventsByDateRange(startDate, endDate).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    // NEW: Get events by date range for specific user
    public List<EventDTO> getUserEventsByDateRange(String userEmail, LocalDateTime startDate, LocalDateTime endDate) {
        log.info("Fetching events between {} and {} for user: {}", startDate, endDate, userEmail);
        return eventRepository.findUserEventsByDateRange(userEmail, startDate, endDate).stream()
                .map(event -> convertToDTOWithUserContext(event, userEmail))
                .collect(Collectors.toList());
    }
    
    public List<EventDTO> getEventsByCategory(EventCategory category) {
        log.info("Fetching events by category: {}", category);
        return eventRepository.findByCategoryOrderByStartAsc(category).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    // NEW: Get events by category for specific user
    public List<EventDTO> getUserEventsByCategory(String userEmail, EventCategory category) {
        log.info("Fetching events by category: {} for user: {}", category, userEmail);
        return eventRepository.findUserEventsByCategory(userEmail, category).stream()
                .map(event -> convertToDTOWithUserContext(event, userEmail))
                .collect(Collectors.toList());
    }
    
    public List<EventDTO> searchEvents(String searchText) {
        log.info("Searching events with text: {}", searchText);
        return eventRepository.searchEvents(searchText).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    // NEW: Search events for specific user
    public List<EventDTO> searchUserEvents(String userEmail, String searchText) {
        log.info("Searching events with text: {} for user: {}", searchText, userEmail);
        return eventRepository.searchUserEvents(userEmail, searchText).stream()
                .map(event -> convertToDTOWithUserContext(event, userEmail))
                .collect(Collectors.toList());
    }
    
    public List<EventDTO> getUpcomingEvents() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextWeek = now.plusDays(7);
        log.info("Fetching upcoming events from {} to {}", now, nextWeek);
        return eventRepository.findUpcomingEvents(now, nextWeek).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    // NEW: Get upcoming events for specific user
    public List<EventDTO> getUserUpcomingEvents(String userEmail) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextWeek = now.plusDays(7);
        log.info("Fetching upcoming events from {} to {} for user: {}", now, nextWeek, userEmail);
        return eventRepository.findUserUpcomingEvents(userEmail, now, nextWeek).stream()
                .map(event -> convertToDTOWithUserContext(event, userEmail))
                .collect(Collectors.toList());
    }
    
    public List<EventDTO> getTodayEvents() {
        LocalDateTime today = LocalDateTime.now();
        log.info("Fetching today's events for: {}", today.toLocalDate());
        return eventRepository.findTodayEvents(today).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    // NEW: Get today's events for specific user
    public List<EventDTO> getUserTodayEvents(String userEmail) {
        LocalDateTime today = LocalDateTime.now();
        log.info("Fetching today's events for user: {} on: {}", userEmail, today.toLocalDate());
        return eventRepository.findUserTodayEvents(userEmail, today).stream()
                .map(event -> convertToDTOWithUserContext(event, userEmail))
                .collect(Collectors.toList());
    }
    
    public EventDTO createEvent(CreateEventRequest request, Long userId, String userEmail) {
        log.info("Creating new event: {} by user: {}", request.getTitle(), userEmail);
        
        Event event = new Event();
        event.setTitle(request.getTitle());
        event.setDescription(request.getDescription());
        event.setStart(request.getStart());
        event.setEnd(request.getEnd());
        event.setLocation(request.getLocation());
        event.setCategory(request.getCategory());
        event.setPriority(request.getPriority());
        event.setIsAllDay(request.getIsAllDay());
        event.setIsRecurring(request.getIsRecurring());
        event.setCreatedBy(userId);
        
        Event savedEvent = eventRepository.save(event);
        
        // Add attendees if provided
        if (request.getAttendees() != null && !request.getAttendees().isEmpty()) {
            List<EventAttendee> attendees = request.getAttendees().stream()
                    .map(email -> {
                        EventAttendee attendee = new EventAttendee();
                        attendee.setEmail(email);
                        attendee.setEvent(savedEvent);
                        return attendee;
                    })
                    .collect(Collectors.toList());
            attendeeRepository.saveAll(attendees);
        }
        
        // Add reminders if provided
        if (request.getReminders() != null && !request.getReminders().isEmpty()) {
            List<EventReminder> reminders = request.getReminders().stream()
                    .map(reminderReq -> {
                        EventReminder reminder = new EventReminder();
                        reminder.setType(reminderReq.getType());
                        reminder.setMinutes(reminderReq.getMinutes());
                        reminder.setEvent(savedEvent);
                        return reminder;
                    })
                    .collect(Collectors.toList());
            reminderRepository.saveAll(reminders);
        }
        
        return getEventByIdWithUserContext(savedEvent.getId(), userEmail);
    }
    
    public EventDTO updateEvent(Long id, CreateEventRequest request, Long userId, String userEmail) {
        log.info("Updating event with id: {} by user: {}", id, userEmail);
        
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + id));
        
        // Check if user has permission to update (owner or attendee)
        boolean isOwner = event.getCreatedBy().equals(userId);
        boolean isAttendee = attendeeRepository.existsByEventIdAndEmail(id, userEmail);
        
        if (!isOwner && !isAttendee) {
            throw new RuntimeException("User does not have permission to update this event");
        }
        
        event.setTitle(request.getTitle());
        event.setDescription(request.getDescription());
        event.setStart(request.getStart());
        event.setEnd(request.getEnd());
        event.setLocation(request.getLocation());
        event.setCategory(request.getCategory());
        event.setPriority(request.getPriority());
        event.setIsAllDay(request.getIsAllDay());
        event.setIsRecurring(request.getIsRecurring());
        
        // Update attendees
        attendeeRepository.deleteByEventId(id);
        if (request.getAttendees() != null && !request.getAttendees().isEmpty()) {
            List<EventAttendee> attendees = request.getAttendees().stream()
                    .map(email -> {
                        EventAttendee attendee = new EventAttendee();
                        attendee.setEmail(email);
                        attendee.setEvent(event);
                        return attendee;
                    })
                    .collect(Collectors.toList());
            attendeeRepository.saveAll(attendees);
        }
        
        // Update reminders
        reminderRepository.deleteByEventId(id);
        if (request.getReminders() != null && !request.getReminders().isEmpty()) {
            List<EventReminder> reminders = request.getReminders().stream()
                    .map(reminderReq -> {
                        EventReminder reminder = new EventReminder();
                        reminder.setType(reminderReq.getType());
                        reminder.setMinutes(reminderReq.getMinutes());
                        reminder.setEvent(event);
                        return reminder;
                    })
                    .collect(Collectors.toList());
            reminderRepository.saveAll(reminders);
        }
        
        eventRepository.save(event);
        return getEventByIdWithUserContext(id, userEmail);
    }
    
    public void deleteEvent(Long id, Long userId, String userEmail) {
        log.info("Deleting event with id: {} by user: {}", id, userEmail);
        
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + id));
        
        // Check if user has permission to delete (only owner can delete)
        if (!event.getCreatedBy().equals(userId)) {
            throw new RuntimeException("Only the event creator can delete this event");
        }
        
        eventRepository.deleteById(id);
    }
    
    // NEW: Get user-specific event statistics
    public EventStatsDTO getUserEventStats(String userEmail) {
        log.info("Calculating event statistics for user: {}", userEmail);
        
        List<Event> userEvents = eventRepository.findUserRelatedEvents(userEmail);
        List<Event> createdEvents = userEvents.stream()
                .filter(event -> {
                    // Check if this user created the event by email lookup
                    // You might need to join with user table here based on your user system
                    return event.getCreatedBy() != null;
                })
                .collect(Collectors.toList());
        
        EventStatsDTO stats = new EventStatsDTO();
        stats.setTotal((long) userEvents.size());
        stats.setWorkEvents((long) userEvents.stream().filter(e -> e.getCategory() == EventCategory.WORK).count());
        stats.setPersonalEvents((long) userEvents.stream().filter(e -> e.getCategory() == EventCategory.PERSONAL).count());
        stats.setHealthEvents((long) userEvents.stream().filter(e -> e.getCategory() == EventCategory.HEALTH).count());
        stats.setEducationEvents((long) userEvents.stream().filter(e -> e.getCategory() == EventCategory.EDUCATION).count());
        stats.setCreatedEvents((long) createdEvents.size());
        stats.setAttendingEvents((long) (userEvents.size() - createdEvents.size()));
        stats.setUpcomingEvents((long) getUserUpcomingEvents(userEmail).size());
        stats.setTodayEvents((long) getUserTodayEvents(userEmail).size());
        
        return stats;
    }
    
    public EventStatsDTO getEventStats() {
        log.info("Calculating event statistics");
        
        EventStatsDTO stats = new EventStatsDTO();
        stats.setTotal(eventRepository.count());
        stats.setWorkEvents(eventRepository.countByCategory(EventCategory.WORK));
        stats.setPersonalEvents(eventRepository.countByCategory(EventCategory.PERSONAL));
        stats.setHealthEvents(eventRepository.countByCategory(EventCategory.HEALTH));
        stats.setEducationEvents(eventRepository.countByCategory(EventCategory.EDUCATION));
        stats.setUpcomingEvents((long) getUpcomingEvents().size());
        stats.setTodayEvents((long) getTodayEvents().size());
        
        return stats;
    }
    
    private EventDTO convertToDTO(Event event) {
        EventDTO dto = new EventDTO();
        dto.setId(event.getId());
        dto.setTitle(event.getTitle());
        dto.setDescription(event.getDescription());
        dto.setStart(event.getStart());
        dto.setEnd(event.getEnd());
        dto.setLocation(event.getLocation());
        dto.setCategory(event.getCategory());
        dto.setPriority(event.getPriority());
        dto.setIsAllDay(event.getIsAllDay());
        dto.setIsRecurring(event.getIsRecurring());
        dto.setCreatedBy(event.getCreatedBy());
        dto.setCreatedAt(event.getCreatedAt());
        dto.setUpdatedAt(event.getUpdatedAt());
        
        // Convert attendees
        if (event.getAttendees() != null) {
            List<EventAttendeeDTO> attendeeDTOs = event.getAttendees().stream()
                    .map(attendee -> {
                        EventAttendeeDTO dto1 = new EventAttendeeDTO();
                        dto1.setId(attendee.getId());
                        dto1.setEmail(attendee.getEmail());
                        dto1.setName(attendee.getName());
                        dto1.setStatus(attendee.getStatus());
                        return dto1;
                    })
                    .collect(Collectors.toList());
            dto.setAttendees(attendeeDTOs);
        } else {
            dto.setAttendees(new ArrayList<>());
        }
        
        // Convert reminders
        if (event.getReminders() != null) {
            List<EventReminderDTO> reminderDTOs = event.getReminders().stream()
                    .map(reminder -> {
                        EventReminderDTO dto2 = new EventReminderDTO();
                        dto2.setId(reminder.getId());
                        dto2.setType(reminder.getType());
                        dto2.setMinutes(reminder.getMinutes());
                        dto2.setIsSent(reminder.getIsSent());
                        return dto2;
                    })
                    .collect(Collectors.toList());
            dto.setReminders(reminderDTOs);
        } else {
            dto.setReminders(new ArrayList<>());
        }
        
        return dto;
    }
    
    // NEW: Convert to DTO with user context for relationship info
    private EventDTO convertToDTOWithUserContext(Event event, String userEmail) {
        EventDTO dto = convertToDTO(event);
        
        // Add user relationship information
        boolean isOwner = event.getCreatedBy() != null; // You might need to join with user table to get creator email
        boolean isAttendee = event.getAttendees() != null && 
                            event.getAttendees().stream()
                                   .anyMatch(attendee -> userEmail.equals(attendee.getEmail()));
        
        // Set relationship flags
        dto.setIsOwner(isOwner);
        dto.setIsAttendee(isAttendee);
        
        // Set user-specific properties for frontend styling
        if (isOwner) {
            dto.setUserRelationship("owner");
        } else if (isAttendee) {
            dto.setUserRelationship("attendee");
        } else {
            dto.setUserRelationship("none");
        }
        
        return dto;
    }
}
