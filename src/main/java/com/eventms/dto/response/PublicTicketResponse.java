package com.eventms.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class PublicTicketResponse {

    private String registrationCode;
    private String participantName;
    private String maskedEmail;
    private String maskedMobile;
    private String organization;
    private Long eventId;
    private String eventName;
    private LocalDate eventDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String venue;
    private String registrationStatus;
    private LocalDateTime registrationTime;
    private String attendanceStatus;
    private LocalDateTime checkInTime;
    private boolean certificateEligible;
    private boolean feedbackSubmitted;

    public PublicTicketResponse(
            String registrationCode,
            String participantName,
            String maskedEmail,
            String maskedMobile,
            String organization,
            Long eventId,
            String eventName,
            LocalDate eventDate,
            LocalTime startTime,
            LocalTime endTime,
            String venue,
            String registrationStatus,
            LocalDateTime registrationTime,
            String attendanceStatus,
            LocalDateTime checkInTime,
            boolean certificateEligible,
            boolean feedbackSubmitted) {
        this.registrationCode = registrationCode;
        this.participantName = participantName;
        this.maskedEmail = maskedEmail;
        this.maskedMobile = maskedMobile;
        this.organization = organization;
        this.eventId = eventId;
        this.eventName = eventName;
        this.eventDate = eventDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.venue = venue;
        this.registrationStatus = registrationStatus;
        this.registrationTime = registrationTime;
        this.attendanceStatus = attendanceStatus;
        this.checkInTime = checkInTime;
        this.certificateEligible = certificateEligible;
        this.feedbackSubmitted = feedbackSubmitted;
    }

    public String getRegistrationCode() {
        return registrationCode;
    }

    public String getParticipantName() {
        return participantName;
    }

    public String getMaskedEmail() {
        return maskedEmail;
    }

    public String getMaskedMobile() {
        return maskedMobile;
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

    public String getRegistrationStatus() {
        return registrationStatus;
    }

    public LocalDateTime getRegistrationTime() {
        return registrationTime;
    }

    public String getAttendanceStatus() {
        return attendanceStatus;
    }

    public LocalDateTime getCheckInTime() {
        return checkInTime;
    }

    public boolean isCertificateEligible() {
        return certificateEligible;
    }

    public boolean isFeedbackSubmitted() {
        return feedbackSubmitted;
    }
}

