package com.eventms.dto.request;

import com.eventms.entity.enums.EventRegistrationStatus;
import jakarta.validation.constraints.NotNull;

public class EventStatusRequest {

    @NotNull(message = "Registration status is required")
    private EventRegistrationStatus registrationStatus;

    public EventRegistrationStatus getRegistrationStatus() {
        return registrationStatus;
    }

    public void setRegistrationStatus(EventRegistrationStatus registrationStatus) {
        this.registrationStatus = registrationStatus;
    }
}

