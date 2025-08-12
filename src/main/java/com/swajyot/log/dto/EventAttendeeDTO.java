package com.swajyot.log.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import com.swajyot.log.model.AttendeeStatus;

import lombok.AllArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventAttendeeDTO {
    private Long id;
    private String email;
    private String name;
    private AttendeeStatus status;
}