package com.eventms.dto.response;

import com.eventms.entity.User;

import java.time.LocalDateTime;

public class AdminOrganizerResponse {

    private Long id;
    private String name;
    private String email;
    private String role;
    private String organization;
    private String managementId;
    private boolean enabled;
    private long eventCount;
    private LocalDateTime createdAt;

    public AdminOrganizerResponse(
            Long id,
            String name,
            String email,
            String role,
            String organization,
            String managementId,
            boolean enabled,
            long eventCount,
            LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
        this.organization = organization;
        this.managementId = managementId;
        this.enabled = enabled;
        this.eventCount = eventCount;
        this.createdAt = createdAt;
    }

    public static AdminOrganizerResponse fromEntity(User user, long eventCount) {
        return new AdminOrganizerResponse(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getRole().name(),
            user.getOrganization(),
            user.getManagementId(),
            user.isEnabled(),
            eventCount,
            user.getCreatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public String getOrganization() {
        return organization;
    }

    public String getManagementId() {
        return managementId;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public long getEventCount() {
        return eventCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
