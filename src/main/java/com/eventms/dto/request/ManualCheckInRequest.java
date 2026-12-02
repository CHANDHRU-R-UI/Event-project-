package com.eventms.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ManualCheckInRequest {

    @NotNull(message = "Event ID is required")
    private Long eventId;

    @NotBlank(message = "Registration code or mobile number is required")
    private String identifier;

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }
}

