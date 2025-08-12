package com.swajyot.log.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import com.swajyot.log.model.ReminderType;

import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventReminderDTO {
    private Long id;
    private ReminderType type;
    private Integer minutes;
    private Boolean isSent;
}
