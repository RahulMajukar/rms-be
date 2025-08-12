package com.swajyot.log.model;

public enum ReminderType {
    POPUP("popup"),
    EMAIL("email"),
    SMS("sms");
    
    private final String value;
    
    ReminderType(String value) {
        this.value = value;
    }
    
    public String getValue() {
        return value;
    }
}
