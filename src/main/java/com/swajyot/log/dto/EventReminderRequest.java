package com.swajyot.log.dto;

import com.swajyot.log.model.ReminderType;

import lombok.Data;


@Data
public class EventReminderRequest {
    private ReminderType type = ReminderType.POPUP;
    private Integer minutes = 15;
}
