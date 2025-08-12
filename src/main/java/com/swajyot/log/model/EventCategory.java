package com.swajyot.log.model;

public enum EventCategory {
    WORK("work"),
    PERSONAL("personal"),
    HEALTH("health"),
    EDUCATION("education");
    
    private final String value;
    
    EventCategory(String value) {
        this.value = value;
    }
    
    public String getValue() {
        return value;
    }
}
