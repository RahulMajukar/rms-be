package com.swajyot.log.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.swajyot.log.model.EventCategory;
import com.swajyot.log.model.EventPriority;

@Data
public class CreateEventRequest {
    @NotBlank(message = "Title is required")
    private String title;
    
    private String description;
    
    @NotNull(message = "Start date is required")
    private LocalDateTime start;
    
    @NotNull(message = "End date is required")
    private LocalDateTime end;
    
    private String location;
    private EventCategory category = EventCategory.WORK;
    private EventPriority priority = EventPriority.MEDIUM;
    private Boolean isAllDay = false;
    private Boolean isRecurring = false;
    
    private List<String> attendees;
    private List<EventReminderRequest> reminders;
}
