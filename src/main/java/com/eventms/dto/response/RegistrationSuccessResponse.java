package com.eventms.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class RegistrationSuccessResponse {

    private String registrationCode;
    private String participantName;
    private String email;
    private String mobile;
    private String organization;
    private Long eventId;
    private String eventName;
    private LocalDate eventDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String venue;
    private LocalDateTime registrationTime;
    private String qrToken;
    private String qrImageBase64;

    public RegistrationSuccessResponse(
            String registrationCode,
            String participantName,
            String email,
            String mobile,
            String organization,
            Long eventId,
            String eventName,
            LocalDate eventDate,
            LocalTime startTime,
            LocalTime endTime,
            String venue,
            LocalDateTime registrationTime,
            String qrToken,
            String qrImageBase64) {
        this.registrationCode = registrationCode;
        this.participantName = participantName;
        this.email = email;
        this.mobile = mobile;
        this.organization = organization;
        this.eventId = eventId;
        this.eventName = eventName;
        this.eventDate = eventDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.venue = venue;
        this.registrationTime = registrationTime;
        this.qrToken = qrToken;
        this.qrImageBase64 = qrImageBase64;
    }

    public String getRegistrationCode() {
        return registrationCode;
    }

    public String getParticipantName() {
        return participantName;
    }

    public String getEmail() {
        return email;
    }

    public String getMobile() {
        return mobile;
    }

    public String getOrganization() {
        return organization;
    }

    public Long getEventId() {
        return eventId;
    }

    public String getEventName() {
        return eventName;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getVenue() {
        return venue;
    }

    public LocalDateTime getRegistrationTime() {
        return registrationTime;
    }

    public String getQrToken() {
        return qrToken;
    }

    public String getQrImageBase64() {
        return qrImageBase64;
    }
}

