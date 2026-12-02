package com.eventms.dto.response;

import java.time.LocalDate;
import java.util.List;

public class DashboardSummaryResponse {

    private long totalEvents;
    private long activeEvents;
    private long totalRegistrations;
    private long totalPresent;
    private long totalAbsent;
    private double overallAttendancePercentage;
    private List<EventStatsRow> events;

    public DashboardSummaryResponse(
            long totalEvents,
            long activeEvents,
            long totalRegistrations,
            long totalPresent,
            long totalAbsent,
            double overallAttendancePercentage,
            List<EventStatsRow> events) {
        this.totalEvents = totalEvents;
        this.activeEvents = activeEvents;
        this.totalRegistrations = totalRegistrations;
        this.totalPresent = totalPresent;
        this.totalAbsent = totalAbsent;
        this.overallAttendancePercentage = overallAttendancePercentage;
        this.events = events;
    }

    public long getTotalEvents() {
        return totalEvents;
    }

    public long getActiveEvents() {
        return activeEvents;
    }

    public long getTotalRegistrations() {
        return totalRegistrations;
    }

    public long getTotalPresent() {
        return totalPresent;
    }

    public long getTotalAbsent() {
        return totalAbsent;
    }

    public double getOverallAttendancePercentage() {
        return overallAttendancePercentage;
    }

    public List<EventStatsRow> getEvents() {
        return events;
    }

    public static class EventStatsRow {
        private Long eventId;
        private String eventName;
        private LocalDate eventDate;
        private String venue;
        private String registrationStatus;
        private Integer capacity;
        private long registeredCount;
        private long availableSeats;
        private long presentCount;
        private long absentCount;
        private double attendancePercentage;

        public EventStatsRow(
                Long eventId,
                String eventName,
                LocalDate eventDate,
                String venue,
                String registrationStatus,
                Integer capacity,
                long registeredCount,
                long availableSeats,
                long presentCount,
                long absentCount,
                double attendancePercentage) {
            this.eventId = eventId;
            this.eventName = eventName;
            this.eventDate = eventDate;
            this.venue = venue;
            this.registrationStatus = registrationStatus;
            this.capacity = capacity;
            this.registeredCount = registeredCount;
            this.availableSeats = availableSeats;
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

        public LocalDate getEventDate() {
            return eventDate;
        }

        public String getVenue() {
            return venue;
        }

        public String getRegistrationStatus() {
            return registrationStatus;
        }

        public Integer getCapacity() {
            return capacity;
        }

        public long getRegisteredCount() {
            return registeredCount;
        }

        public long getAvailableSeats() {
            return availableSeats;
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
}

