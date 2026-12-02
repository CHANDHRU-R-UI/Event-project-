package com.eventms.dto.response;

import com.eventms.entity.Event;

import java.time.LocalDate;
import java.time.LocalTime;

public class PublicEventResponse {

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

    public PublicEventResponse(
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
            String registrationStatus) {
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
    }

    public static PublicEventResponse fromEntity(Event event, long registeredCount) {
        long available = Math.max(0L, event.getCapacity() - registeredCount);
        return new PublicEventResponse(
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
            event.getRegistrationStatus().name()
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
}

