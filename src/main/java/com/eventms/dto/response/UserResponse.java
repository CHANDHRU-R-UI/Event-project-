package com.eventms.dto.response;

import com.eventms.entity.User;

public class UserResponse {

    private Long id;
    private String name;
    private String email;
    private String role;
    private String organization;
    private String managementId;

    public UserResponse(Long id, String name, String email, String role, String organization, String managementId) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
        this.organization = organization;
        this.managementId = managementId;
    }

    public static UserResponse fromEntity(User user) {
        return new UserResponse(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getRole().name(),
            user.getOrganization(),
            user.getManagementId()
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
}
