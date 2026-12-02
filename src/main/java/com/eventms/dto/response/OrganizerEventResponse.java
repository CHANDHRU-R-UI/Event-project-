package com.eventms.dto.response;

import com.eventms.entity.Event;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class OrganizerEventResponse {

    private Long id;
    private String eventName;
    private String description;
    private LocalDate eventDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String venue;
    private Integer capacity;
    private long registeredCount;
    private long availableSeats;
    private String registrationStatus;
    private String createdByName;
    private LocalDateTime createdAt;

    public OrganizerEventResponse(
            Long id,
            String eventName,
            String description,
            LocalDate eventDate,
            LocalTime startTime,
            LocalTime endTime,
            String venue,
            Integer capacity,
            long registeredCount,
            long availableSeats,
            String registrationStatus,
            String createdByName,
            LocalDateTime createdAt) {
        this.id = id;
        this.eventName = eventName;
        this.description = description;
        this.eventDate = eventDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.venue = venue;
        this.capacity = capacity;
        this.registeredCount = registeredCount;
        this.availableSeats = availableSeats;
        this.registrationStatus = registrationStatus;
        this.createdByName = createdByName;
        this.createdAt = createdAt;
    }

    public static OrganizerEventResponse fromEntity(Event event, long registeredCount) {
        long available = Math.max(0L, event.getCapacity() - registeredCount);
        return new OrganizerEventResponse(
            event.getId(),
            event.getEventName(),
            event.getDescription(),
            event.getEventDate(),
            event.getStartTime(),
            event.getEndTime(),
            event.getVenue(),
            event.getCapacity(),
            registeredCount,
            available,
            event.getRegistrationStatus().name(),
            event.getCreatedBy() != null ? event.getCreatedBy().getName() : "Organizer",
            event.getCreatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public String getEventName() {
        return eventName;
    }

    public String getDescription() {
        return description;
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

    public Integer getCapacity() {
        return capacity;
    }

    public long getRegisteredCount() {
        return registeredCount;
    }

    public long getAvailableSeats() {
        return availableSeats;
    }

    public String getRegistrationStatus() {
        return registrationStatus;
    }

    public String getCreatedByName() {
        return createdByName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}

