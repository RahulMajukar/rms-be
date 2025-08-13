package com.swajyot.log.dto;

import lombok.Data;

@Data
public class EventStatsDTO {
    private Long total;
    private Long workEvents;
    private Long personalEvents;
    private Long healthEvents;
    private Long educationEvents;
    private Long upcomingEvents;
    private Long todayEvents;
    
    // NEW: User-specific stats
    private Long createdEvents;
    private Long attendingEvents;
}
