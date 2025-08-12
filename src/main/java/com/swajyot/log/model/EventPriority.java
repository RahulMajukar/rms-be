package com.swajyot.log.model;

public enum EventPriority {
    LOW("low"),
    MEDIUM("medium"),
    HIGH("high");
    
    private final String value;
    
    EventPriority(String value) {
        this.value = value;
    }
    
    public String getValue() {
        return value;
    }
}
