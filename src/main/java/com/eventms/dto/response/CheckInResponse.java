package com.eventms.dto.response;

import com.eventms.entity.Attendance;
import com.eventms.entity.Event;
import com.eventms.entity.Registration;

import java.time.LocalDateTime;

public class CheckInResponse {

    private Long registrationId;
    private String registrationCode;
    private String participantName;
    private String email;
    private String mobile;
    private String organization;
    private Long eventId;
    private String eventName;
    private String attendanceStatus;
    private LocalDateTime checkInTime;
    private String checkedInByName;
    private String message;

    public CheckInResponse(
            Long registrationId,
            String registrationCode,
            String participantName,
            String email,
            String mobile,
            String organization,
            Long eventId,
            String eventName,
            String attendanceStatus,
            LocalDateTime checkInTime,
            String checkedInByName,
            String message) {
        this.registrationId = registrationId;
        this.registrationCode = registrationCode;
        this.participantName = participantName;
        this.email = email;
        this.mobile = mobile;
        this.organization = organization;
        this.eventId = eventId;
        this.eventName = eventName;
        this.attendanceStatus = attendanceStatus;
        this.checkInTime = checkInTime;
        this.checkedInByName = checkedInByName;
        this.message = message;
    }

    public static CheckInResponse fromAttendance(Attendance attendance, String message) {
        Registration reg = attendance.getRegistration();
        Event evt = reg.getEvent();
        return new CheckInResponse(
            reg.getId(),
            reg.getRegistrationCode(),
            reg.getParticipantName(),
            reg.getEmail(),
            reg.getMobile(),
            reg.getOrganization(),
            evt.getId(),
            evt.getEventName(),
            attendance.getAttendanceStatus().name(),
            attendance.getCheckInTime(),
            attendance.getCheckedInBy() != null ? attendance.getCheckedInBy().getName() : "Organizer",
            message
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

    public String getAttendanceStatus() {
        return attendanceStatus;
    }

    public LocalDateTime getCheckInTime() {
        return checkInTime;
    }

    public String getCheckedInByName() {
        return checkedInByName;
    }

    public String getMessage() {
        return message;
    }
}

