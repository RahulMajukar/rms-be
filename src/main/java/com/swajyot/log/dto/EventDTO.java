package com.swajyot.log.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.swajyot.log.model.EventCategory;
import com.swajyot.log.model.EventPriority;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventDTO {
    private Long id;
    private String title;
    private String description;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime start;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime end;
    
    private String location;
    private EventCategory category;
    private EventPriority priority;
    private Boolean isAllDay;
    private Boolean isRecurring;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    private List<EventAttendeeDTO> attendees;
    private List<EventReminderDTO> reminders;
    
    // NEW: User relationship fields
    private Boolean isOwner;
    private Boolean isAttendee;
    private String userRelationship; // "owner", "attendee", "none"
}
