package com.eventms.dto.response;

import com.eventms.entity.Attendance;
import com.eventms.entity.Registration;

import java.time.LocalDateTime;

public class ParticipantResponse {

    private Long registrationId;
    private String registrationCode;
    private String participantName;
    private String email;
    private String mobile;
    private String organization;
    private Long eventId;
    private String eventName;
    private LocalDateTime registrationTime;
    private String registrationStatus;
    private String attendanceStatus;
    private LocalDateTime checkInTime;
    private String checkedInByName;

    public ParticipantResponse(
            Long registrationId,
            String registrationCode,
            String participantName,
            String email,
            String mobile,
            String organization,
            Long eventId,
            String eventName,
            LocalDateTime registrationTime,
            String registrationStatus,
            String attendanceStatus,
            LocalDateTime checkInTime,
            String checkedInByName) {
        this.registrationId = registrationId;
        this.registrationCode = registrationCode;
        this.participantName = participantName;
        this.email = email;
        this.mobile = mobile;
        this.organization = organization;
        this.eventId = eventId;
        this.eventName = eventName;
        this.registrationTime = registrationTime;
        this.registrationStatus = registrationStatus;
        this.attendanceStatus = attendanceStatus;
        this.checkInTime = checkInTime;
        this.checkedInByName = checkedInByName;
    }

    public static ParticipantResponse fromEntities(Registration reg, Attendance attendance) {
        return new ParticipantResponse(
            reg.getId(),
            reg.getRegistrationCode(),
            reg.getParticipantName(),
            reg.getEmail(),
            reg.getMobile(),
            reg.getOrganization(),
            reg.getEvent().getId(),
            reg.getEvent().getEventName(),
            reg.getRegistrationTime(),
            reg.getRegistrationStatus().name(),
            attendance != null ? attendance.getAttendanceStatus().name() : "NOT_CHECKED_IN",
            attendance != null ? attendance.getCheckInTime() : null,
            attendance != null && attendance.getCheckedInBy() != null
                ? attendance.getCheckedInBy().getName()
                : null
        );
    }

    public Long getRegistrationId() {
        return registrationId;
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

    public LocalDateTime getRegistrationTime() {
        return registrationTime;
    }

    public String getRegistrationStatus() {
        return registrationStatus;
    }

    public String getAttendanceStatus() {
        return attendanceStatus;
    }

    public LocalDateTime getCheckInTime() {
        return checkInTime;
    }

    public String getCheckedInByName() {
        return checkedInByName;
    }
}

