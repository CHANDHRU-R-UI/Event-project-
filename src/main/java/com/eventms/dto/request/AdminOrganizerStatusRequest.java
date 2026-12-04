package com.eventms.dto.request;

import jakarta.validation.constraints.NotNull;

public class AdminOrganizerStatusRequest {

    @NotNull(message = "Enabled status is required")
    private Boolean enabled;

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
