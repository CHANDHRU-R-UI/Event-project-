package com.eventms.dto.response;

public class AttendanceSummaryResponse {

    private Long eventId;
    private String eventName;
    private Integer capacity;
    private long totalRegistered;
    private long presentCount;
    private long absentCount;
    private double attendancePercentage;

    public AttendanceSummaryResponse(
            Long eventId,
            String eventName,
            Integer capacity,
            long totalRegistered,
            long presentCount,
            long absentCount,
            double attendancePercentage) {
        this.eventId = eventId;
        this.eventName = eventName;
        this.capacity = capacity;
        this.totalRegistered = totalRegistered;
        this.presentCount = presentCount;
        this.absentCount = absentCount;
        this.attendancePercentage = attendancePercentage;
    }

    public Long getEventId() {
        return eventId;
    }

    public String getEventName() {
        return eventName;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public long getTotalRegistered() {
        return totalRegistered;
    }

    public long getPresentCount() {
        return presentCount;
    }

    public long getAbsentCount() {
        return absentCount;
    }

    public double getAttendancePercentage() {
        return attendancePercentage;
    }
}

